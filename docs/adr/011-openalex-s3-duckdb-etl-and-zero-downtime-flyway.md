# ADR-011: OpenAlex S3 Parquet DuckDB 선택 추출 · PG `COPY` 적재 · 무중단 Flyway 전략

- **상태:** `Accepted` (`2026-12-24`, `v2.1-alpha / Stage 1`)
- **관련 요구사항:** `FR-104`, `FR-404`, `NFR-08`
- **관련 스키마:** [`V7__add_authors_redirects_and_sync_watermarks.sql`](../../backend/src/main/resources/db/migration/V7__add_authors_redirects_and_sync_watermarks.sql) (`CL-PPR-SQL-004`)

---

## 1. 배경 (Context)
- CiteLens v2.0의 실데이터는 REST API 기반 Snowball 수집(`333편`, `1,256간선`)에 머물러 있어 **10만~50만 편 규모의 인덱스/그래프/벡터 변곡점(`EXP-08`)**을 증명하기 어렵다.
- 실시간 REST API로 50만 편을 수집하면 OpenAlex 일일 크레딧 예산(`$1/day`)과 Semantic Scholar `1 RPS` 제한에 즉시 차단된다.
- 반면 OpenAlex 공식 S3 공개 버킷(`s3://openalex`, `2026-10-14` 기준 `464,765,468건`, Parquet `744 GB`)을 전량 내려받는 것도 단일 개발 머신에는 비효율적이다.

## 2. 검토한 대안 (Options Considered)
1. **대안 A (기각):** REST API Snowball 반복 수집 → 예산·RPS 한계 및 며칠~수주 소요.
2. **대안 B (기각):** OpenAlex Parquet 전체(`744 GB`) 로컬 동기화 → 네트워크·디스크·추출 시간 과다.
3. **대안 C (채택):** **독립 DuckDB CLI `v2.0.1` + `httpfs` 익명 HTTPS**(`https://openalex.s3.amazonaws.com/data/parquet/works/...`, `AWS_*` 환경변수 제거)로 필요한 컬럼과 최신 파티션만 원격 투영 추출 → **PostgreSQL `UNLOGGED` 스테이징 `COPY` + 멱등 `ON CONFLICT` 병합**.
   - 기존 333편 데모 DB(`citelens`)를 보호하기 위해 적재 기본 대상을 **`citelens_scale`** DB로 격리한다.

## 3. 실전 데이터 함정 3가지 + 컨테이너/보안 방어 설계
1. **`updated_date` 워터마크 누락 함정:**
   - OpenAlex의 `fwci`, `cited_by_percentile_year`는 재계산되어도 `updated_date`를 갱신하지 않는다.
   - `ingestion_sync_watermarks`에서 `METADATA`와 `METRICS_ONLY`를 분리하고, `--mode metrics-only` 경량 갱신 경로를 별도로 제공한다.
2. **엔티티 병합·삭제 고아 엣지 방어:**
   - `2026-10-14` 공개 버킷 기준 삭제 로그는 `data/parquet/works/deleted_ids.csv.gz`, 과거 병합 로그는 `legacy-data/merged_ids/works/*.csv.gz`에 위치한다.
   - `paper_id_redirects` 테이블과 전이 병합 해석(cycle guard) + `deleted_ids` 소프트 제외(`EXCLUDED_NOISE`) + 양 끝단 `paper_external_ids` 조인 삽입으로 **고아 간선 0건**을 보장한다.
3. **Flyway `CREATE INDEX CONCURRENTLY` 교착 선제 대비 (`V8` 예고):**
   - 50만 편 운영 테이블에 일반 `CREATE INDEX`를 실행하면 `SHARE` 락으로 모든 쓰기가 차단된다.
   - `V8`의 `halfvec(768)` 및 MV 인덱스 생성 시 `executeInTransaction=false` + `flyway.postgresql.transactional.lock=false`(또는 `BaseCallback`)로 `virtualxid` 대기 교착을 차단한다.
4. **`pgvector 1.0.0-pg16-trixie` 보안·콜레이션·`/dev/shm` 방어:**
   - 기존 `citelens_pg_data` 볼륨(부동 태그 `pgvector/pgvector:pg16`)은 이미 **`pgvector 1.0.0` + `glibc 2.41` (Debian Trixie)**로 생성되어 있었으며, `0.8.4-pg16`(Bookworm `glibc 2.36`) 지정 시 `extension "vector" has no update path from version "1.0.0" to version "0.8.4"` 및 콜레이션 불일치 경고가 발생함을 실사했다.
   - 따라서 `CVE-2026-3172`·`0.8.3` `VACUUM` 손상 패치를 모두 포함하면서 기존 볼륨과 완벽히 호환되는 **`pgvector/pgvector:1.0.0-pg16-trixie`**로 이미지를 고정하고, `V7`의 `ALTER EXTENSION vector UPDATE;`는 `installed_version < default_version` 버전 비교 `DO $$` 가드로 보호한다. *(참고: `pgvector 1.0`에서는 `hnsw.iterative_scan` 기본값이 `strict_order`이므로 `Stage 2` `V8` 검색 어댑터에서 `relaxed_order` 명시가 필수다.)*
   - 병렬 HNSW 빌드 시 Docker 기본 `shm_size=64MB` 크래시를 막기 위해 `docker-compose.yml`에 **`shm_size: 2gb`**를 명시한다(소형 컨테이너 재현은 `docker-compose.cloud-sizing.yml`로 분리).

## 4. 전환 임계점 (Re-evaluation Triggers)
- 일 증분 동기화 규모가 **100만 행 이상**이거나 `COPY` 스테이징 병합 배치가 **30분 이상** 소요될 경우, 날짜 파티션 기반 별도 ETL 워커 컨테이너로 분리한다.
- OpenAlex가 `legacy-data/merged_ids/` 이후 신규 병합 로그 경로를 재개하면 `load_redirects` 수집 URL 목록에 즉시 추가한다.
