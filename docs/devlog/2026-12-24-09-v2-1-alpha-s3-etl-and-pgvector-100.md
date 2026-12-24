# 2026-12-24 (09) — `v2.1-alpha (Stage 1)`: OpenAlex S3 DuckDB ETL · `COPY` 적재 · `pgvector 1.0.0-trixie` · `V7` 스키마

- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 마일스톤:** `CiteLens v2.1-alpha` (`Stage 1` / 단계별 확장 로드맵 착수, Track C 클라우드 배포 보류)
- **관련 요구사항:** `FR-104`, `FR-404`, `NFR-08`, `NFR-06`
- **관련 ADR / 문서:** [`ADR-011`](../adr/011-openalex-s3-duckdb-etl-and-zero-downtime-flyway.md), [`DECISION_RETROSPECTIVE.md`](../architecture/DECISION_RETROSPECTIVE.md), [`EXPERIMENTS_MATRIX.md`](../benchmarks/EXPERIMENTS_MATRIX.md)

---

## 1. 작업 목표
- 고도화 전략 문서를 분석해 CiteLens의 확장 로드맵(`v2.1 → v2.6`, 50만 편 풀 스케일업, Track C 클라우드 배포 추후 결정)을 [`프로젝트기획.md`](../프로젝트기획.md) `v0.5`·[`EXPERIMENTS_MATRIX.md`](../benchmarks/EXPERIMENTS_MATRIX.md)·[`WORK_DASHBOARD.md`](../../WORK_DASHBOARD.md)에 공식 반영한다.
- `Stage 1` (`v2.1-alpha`) 기반으로서 작업 위생(`.antigravityignore`), 컨테이너 `shm_size: 2gb`·`pgvector` 고정 태그, `V7` 스키마(`authors`/`paper_authors`/`paper_id_redirects`/`ingestion_sync_watermarks`), **OpenAlex S3 Parquet DuckDB 선택 추출 + PostgreSQL `UNLOGGED COPY` 멱등 적재 파이프라인**을 구축·실측한다.

---

## 2. 채팅 Q&A 및 의사결정 로그
1. **확장 범위 결정:** 단계별 확장 로드맵 중 **핵심 백엔드·학술·관측·수평 확장·MCP(`Stage 1~7`) 우선 진행**, 클라우드 실배포(`Track C`)는 추후 결정으로 확정.
2. **스케일 목표:** 현재 머신(`15 GiB RAM / 8 vCPU / 950 GiB 여유 디스크`, `Swap: 0B`)을 활용해 **`EXP-08` 50만 편 풀 스케일업** 채택.
3. **실사 기반 3대 설계 교정 (가설 → 실측 → 수정):**
   - **OpenAlex S3 경로 실사:** 추정 경로(`data/merged_ids/`)는 존재하지 않고, `2026-10-14` 기준 `deleted_ids.csv.gz`는 `data/parquet/works/` 아래, `merged_ids`는 `legacy-data/merged_ids/works/` 아래에 있음을 확인.
   - **`pgvector` 태그 다운그레이드 충돌 포착:** `0.8.4-pg16`(Bookworm `glibc 2.36`) 적용 시 기존 부동 태그 `citelens_pg_data` 볼륨이 이미 **`pgvector 1.0.0 / glibc 2.41` (Trixie)**로 생성되어 있어 `extension "vector" has no update path from version "1.0.0" to version "0.8.4"` 및 콜레이션 불일치 경고가 발생 → **`pgvector/pgvector:1.0.0-pg16-trixie`**로 고정하고 `V7`을 버전 비교(`installed_version < default_version`) `DO $$` 가드로 보호함. *(`Stage 2` `V8`에서 `pgvector 1.0` 기본값 `strict_order` 대신 `relaxed_order` 명시 필수!)*
   - **DuckDB 설치 & `RETURNING` 매핑 무결성:** 호스트에 `python3-venv`가 없어 독립 **DuckDB CLI `v2.0.1`** 바이너리를 `.venv-etl/bin/duckdb`에 설치했고, `merge_staging.sql`의 `INSERT ... RETURNING id` 순서 의존 잠재 버그를 `nextval()` 선할당 명시적 매핑으로 제거함.

---

## 3. 구현 및 변경 내역
- **작업 위생 · 기획 · 거버넌스:** [`.antigravityignore`](../../.antigravityignore), [`.gitignore`](../../.gitignore), [`index_codebase.py`](../../.agents/skills/agent-coding-workflow/scripts/index_codebase.py) (`FR-103~602`, `NFR-08~10`), [`docs/프로젝트기획.md`](../프로젝트기획.md) (`v0.5`), [`EXPERIMENTS_MATRIX.md`](../benchmarks/EXPERIMENTS_MATRIX.md) (`EXP-08~12`), [`ADR-011`](../adr/011-openalex-s3-duckdb-etl-and-zero-downtime-flyway.md), [`DECISION_RETROSPECTIVE.md`](../architecture/DECISION_RETROSPECTIVE.md)
- **인프라 보강:** [`docker-compose.yml`](../../docker-compose.yml) (`pgvector:1.0.0-pg16-trixie`, `shm_size: 2gb`, `mem_limit: 4g`, `shared_buffers=1GB`, `maintenance_work_mem=512MB`), [`docker-compose.cloud-sizing.yml`](../../docker-compose.cloud-sizing.yml) (소형 컨테이너 재현 오버라이드), [`AbstractIntegrationTest.java`](../../backend/src/test/java/com/citelens/support/AbstractIntegrationTest.java) (`1.0.0-pg16-trixie`, `256MiB` shm)
- **DB 스키마 · 테스트:** [`V7__add_authors_redirects_and_sync_watermarks.sql`](../../backend/src/main/resources/db/migration/V7__add_authors_redirects_and_sync_watermarks.sql) (`CL-PPR-SQL-004`), [`CL-PPR-SQL-004.md`](../code-map/modules/paper/CL-PPR-SQL-004.md), [`FlywayMigrationIntegrationTest.java`](../../backend/src/test/java/com/citelens/migration/FlywayMigrationIntegrationTest.java)
- **ETL 파이프라인 (`scripts/etl/`):** `requirements.txt`, `setup_etl_env.sh`, `extract_openalex_s3.py`, `merge_staging.sql`, `load_postgres_copy.sh` (기본 대상 DB `citelens_scale` 격리), `test_etl_pipeline.py`

---

## 4. 검증 및 수치
| 검증 항목 | 명령 / 환경 | 결과 |
| --- | --- | --- |
| 거버넌스 · 인덱스 | `index_codebase.py --sync` · `validate_code_rules.py --strict` | **`183/183`** 컴포넌트, 위반/드리프트 `0건` |
| Backend 클린 테스트 | `backend/gradlew -p backend clean test --no-daemon` (`pgvector:1.0.0-pg16-trixie`) | **`24 suites / 84 tests / 0 failures`** (`31s`) |
| Frontend 타입 · 테스트 | `npm --prefix frontend run typecheck && npm --prefix frontend test` | **`8 files / 18 passed`** (`1.30s`) |
| ETL 오프라인 단위 테스트 | `python3 -m unittest scripts/etl/test_etl_pipeline.py -v` | **`2/2 passed`** (`0.247s`, `ResourceWarning` `0건`) |
| `citelens` 기존 데모 DB 무결성 | `1.0.0-pg16-trixie` 재기동 후 SQL 확인 | 콜레이션 경고 **`0건`**, `/dev/shm` **`2.0G`**, `vector` **`1.0.0`**, `papers=333`, `embeddings=333`, `lenses=3` |
| 실 OpenAlex S3 추출 (5,000편) | `extract_openalex_s3.py --target-papers 5000 --max-shards 1` | **`45.568s`** (API 크레딧 `0건`), `5,000`편 / `5,619`저자 / `15,967`저자-논문 / `9,605`후보 간선 (`PREPRINT 4,776`, `VERIFIED_HIGH 202`, `PEER_REVIEWED 22`) |
| 실 OpenAlex S3 `metrics-only` (500건) | `extract_openalex_s3.py --mode metrics-only --target-papers 500` | **`6.172s`**, `500`행 |
| `citelens_scale` 1차 `COPY` 적재 | `load_postgres_copy.sh --db citelens_scale` (`V1..V7` 생성 포함) | **`2,973 ms`**, `papers=5,000`, `authors=5,619`, `paper_authors=15,696`, **`orphan_edges=0`** |
| `citelens_scale` 2차 재실행 (멱등성) | 동일 `load_postgres_copy.sh` 재실행 | **`1,302 ms`**, 신규 삽입 **`0건`** (중복 `0건`), `orphan_edges=0` |
| `citelens_scale` `metrics-only` 갱신 | `load_postgres_copy.sh --mode metrics-only` | **`492 ms`**, `UPDATE 500`, `METRICS_ONLY` 워터마크 기록 확인 |

- *관찰 메모:* 최신 tail 샤드(`updated_date=2026-10-14/part_0159.parquet`) 단건 5,000편에서는 `PREPRINT` 비중이 높고 내부 교차 간선(`citation_edges_total`)이 `0`이었다. `Stage 2` `EXP-08` 50만 편 추출에서는 다중 샤드 + 동료심사/인용 연결 밀도 기준 필터를 결합해 풍부한 내부 인용망을 확보한다.

---

## 5. 다음 작업 (Next Step — `Stage 2` `v2.1`)
- [ ] `V8__halfvec_hnsw_and_facet_materialized_views.sql` (`executeInTransaction=false`, `flyway.postgresql.transactional.lock=false` 비-트랜잭션 `CREATE INDEX CONCURRENTLY`, `halfvec(768)` 표현식 HNSW, `mv_paper_facet_stats`, `mv_citation_hub_stats`)
- [ ] `JdbcPaperVectorSearchAdapter`에 `SET LOCAL hnsw.iterative_scan = relaxed_order; SET LOCAL hnsw.max_scan_tuples = 20000;` 적용 (`pgvector 1.0` 기본값 `strict_order` 대응)
- [ ] `citelens_scale`에 **10K → 50K → 100K → 250K → 500K** 실데이터 적재 후 `EXP-08` (`vector` vs `halfvec` vs `bit+rerank`, `shm_size`, `iterative_scan`, MV, `autovacuum` bloat) 실측 및 `ADR-010` 확정

---

## 6. 클라우드 배포 비용 조사 및 기획 조정 (`ADR-017`)
- **질문 및 제약:** 예산 \$0 환경에서 GCP 외 클라우드 무료 옵션과 AWS 미경험 시 전략(AWS vs GCP, 또는 배포 준비까지만 완결) 재검토.
- **2026 실사 결과 요약:**
  - **AWS Free Plan (2025.07 개편):** 가입 **\$100 + 온보딩 태스크 \$100 = 6개월 \$200 크레딧**, Free 계정 선택 시 초과 청구 **물리 차단**. 단, **App Runner 신규 가입 중단(`2026-04-30`)** → ECS Fargate/Express 또는 EC2 ARM(`t4g.small`), **NAT Gateway(~\$32.85/월)** 배제, RDS `gp3` 과금 함정 회피(DB는 Neon Free).
  - **영구 \$0 무카드 데이터·정적 계층:** Cloudflare Pages(대역폭 무제한) + Neon Postgres Free(`1 GB`, `pgvector`/`halfvec`, 월 100 CU-시간, 7일 정지 없음) + Upstash Redis Free(월 50만 커맨드, Lua `EVAL`/Streams/`rediss://`).
  - **무카드 컴퓨트 & 대안:** Azure for Students(대학 이메일 무카드 \$100/12개월 + Container Apps Always Free), Koyeb/Render Free(`512 MB` → `-Xmx280m` + AppCDS), GCP Cloud Run `asia-east1`(Tier 1, 단 하드 컷오프 없음), Oracle ARM(2 OCPU/12 GB 하향 + 품절 극심), **로컬 배포 준비 + `cloudflared` 임시 터널**.
- **조정된 `Stage 2~8` 반영 사항 ([`ADR-017`](../adr/017-zero-cost-finops-cloud-neutral-deployment.md)):** `export_demo_subset.sh`(`Stage 2`) → `dispatch-mode=poll|on-demand`(`Stage 5/7`) → `application-prod-free.yml`(`Stage 6`) → `infra/aws-terraform/` + `512MB` AppCDS 검증(`Stage 7~8`).

---

## 7. 구현 전 프리모템 감사 및 설계 마진 고정 (`M-01` ~ `M-12`)
- **목적:** `/goal` 요청에 따라 `Stage 2~8` 구현 중 터질 수 있는 잠재 버그와 설계 공백을 코드 실사로 사전 포착하고 단일 규격 문서([`V2_1_TO_V3_0_ENGINEERING_MARGINS.md`](../specs/V2_1_TO_V3_0_ENGINEERING_MARGINS.md))에 고정.
- **포착된 핵심 지뢰 6선:** ① `JdbcPaperVectorSearchAdapter` 트랜잭션 부재(`SET LOCAL` autocommit 무력화), ② `FORWARD` 역방향 인덱스 `base_edge_score DESC` 누락, ③ `uq_analysis_jobs_idempotency` vs DLQ 재처리 충돌(`fencing_token` 도입), ④ 서버리스 `on-demand` `202` 이후 CPU 동결(SSE 연결 중 `Semaphore(4)` 실행), ⑤ `NFR-07` 2문장 상한 vs Evidence Jump 컨텍스트 충돌(`<=4문장 / <=1,200자` 명시 개정), ⑥ Spring Security 도입 시 기존 84개 테스트 `401` 충돌(`X-Admin-Api-Key` + `application-test.yml`).
- **추가 고정 사항:** `V8`~`V12` DDL 청사진(Flyway 10 `transactional-lock=false` + `.sql.conf`), 12개 REST API 계약 매트릭스, 크기 상한 임박 파일 분리 맵(`JdbcAnalysisJobOutboxAdapter 221줄`, `JdbcPaperLensAdapter 219줄`, `App.tsx 174줄`), 비로그인 서명 토큰 워크스페이스(`SHA-256` 해시), `512MB` AppCDS JVM 프로필(`-Xmx280m`).
