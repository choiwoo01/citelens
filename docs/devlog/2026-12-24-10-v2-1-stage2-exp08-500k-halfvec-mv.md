# [2026-12-24-10] `CiteLens v2.1 (Stage 2)` — `V8` `halfvec(768)` · `relaxed_order` · MV 리프레시 API · `500K` `EXP-08`

- **작성일:** `2026-12-24`
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 버전 / 마일스톤:** `CiteLens v2.1 (Stage 2)`
- **관련 요구사항:** `FR-101`, `FR-104`, `FR-301`, `NFR-01`, `NFR-02`, `NFR-08`
- **관련 ADR / 벤치마크:** [`ADR-010`](../adr/010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md) · [`EXP-08` 리포트](../benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md) · [`M-01`/`M-02` 규격](../specs/V2_1_TO_V3_0_ENGINEERING_MARGINS.md)

---

## 1. 작업 목표
- `v2.1 (Stage 2)` 범위인 비-트랜잭션 `V8` 마이그레이션(`halfvec(768)` HNSW 컷오버, `FORWARD` 역방향 Top-M 인덱스, 패싯·허브 `Materialized View`), `JdbcPaperVectorSearchAdapter`의 `@Transactional(readOnly=true)` + `hnsw.iterative_scan=relaxed_order`, `POST /api/v1/admin/views/refresh`(Advisory Lock `409 Conflict`), Neon Free 데모 서브셋(`export_demo_subset.sh`), **실제 OpenAlex S3 500,000편 `EXP-08` 벤치마크**, 및 Zero-Trust Audit #1을 완료한다.

## 2. 채팅 Q&A 및 가설 기반 엔지니어링 로그

1. **[OpenAlex S3 원격 스트리밍 병목 → 로컬 NVMe 병렬 다운로드 + DuckDB 슬림 투영]**
   - **가설:** DuckDB `httpfs`로 원격 S3 Parquet을 스트리밍하면 디스크 캐시 없이 500K 추출이 가능하다.
   - **관측 지표 / 실패 원인:** 15분간 `191,629`행(`2.9G` JSONL, 행당 `~15KB`, 분당 `12.8K`행)으로 700K 완료까지 55분 소요 예상. `authorships`/`locations` 내 미사용 하위 배열(`institutions`, `affiliations`, `lineage`)이 직렬화 비용을 폭증시켰다.
   - **수정 결과:** `task-2852`를 중단하고 `curl --parallel` 로컬 캐싱 + DuckDB v2.0.1 `lambda x:` 슬림 구조체 투영(`--order-by-citations --max-refs 0`)으로 전환. 5,000편 추출이 **`45.568s → 1.895s` (24.0×)**로 단축됨.

2. **[7샤드 내부 간선 밀도 미달(`408K`) → 28샤드 `1,665,759건` `M-02` 통과]**
   - **가설:** `part_0000`~`part_0006` 7개 샤드(`581K` `cit>=5`)면 500K `M-02` 품질 게이트(`>= 1.5M` 내부 간선)를 통과한다.
   - **관측 지표 / 실패 원인:** 실측 결과 `cit>=5` `[1:80]` 간선은 `289,326건`, 상위 500K 전체 `referenced_works`는 `408,251건`으로 기준 미달. `1/4/7` 샤드 성장 곡선(`6,470 → 23,303 → 38,651`)에서 샤드 수에 거의 선형 비례함을 실증.
   - **수정 결과:** 21개 샤드(`part_0007`~`part_0027`, 총 28샤드)를 추가 병렬 수신하고 `--order-by-citations --max-refs 0`으로 추출해 **내부 간선 `1,665,759건`, 동료심사 `95.33%`, 최대 허브 `in-degree 3,150` (`hubs>=500` `28개`), 철회 `285편`**으로 `M-02`를 전면 통과(이후 원시 `19G` Parquet 캐시 회수).

3. **[고유 768d 벡터 생성 & 오버필터링 인덱스 선택 함정]**
   - **가설:** 32개 군집 벡터 공유 시 중복 tie가 `Recall@10`을 왜곡하므로 `32 × 64³` 고유 단위 벡터로 교체하고, 저선택도 필터(`has_code=true`)로 `iterative_scan` 효과를 실측한다.
   - **관측 지표 / 실패 원인:** `has_code=true`(`971`건)는 기존 부분 인덱스 `idx_papers_active_has_code`를 선택해 HNSW를 우회함. 또한 `bit(768)` BQ는 24개 신호 + 744개 노이즈 차원에서 부호 손실로 `Recall@10=0.04`로 붕괴.
   - **수정 결과:** 비인덱스 `fwci >= 50` (`13,559`건, `2.85%`)로 재검증해 **`Index Scan using idx_papers_peer_reviewed_halfvec_hnsw` 자연 선택**을 확인하고 **`off` `1/10 (0.10)` → `strict_order` `10/10 (0.80)` → `relaxed_order` `10/10 (0.90)`**를 실증. `ef_search` `40→100→200` 곡선(`0.55→0.67→0.79`)도 확보함.

4. **[Flyway 10 비-트랜잭션 컷오버 · `SET LOCAL` Autocommit 무력화 차단 (`M-01`)]**
   - `application.yml` `spring.flyway.postgresql.transactional-lock: false` + `V8__*.sql.conf` (`executeInTransaction=false`), `V8` 본문 내 `BEGIN/COMMIT` 배제로 Flyway 10과 `psql` autocommit 모두 동일 동작 검증.
   - `JdbcPaperVectorSearchAdapter.searchByVector()`에 `@Transactional(readOnly = true)`를 부여해 `SET LOCAL hnsw.iterative_scan = relaxed_order`가 즉시 소멸하던 문제를 차단.

## 3. 구현 및 변경 내역
- **SQL / 설정:** `application.yml`, `V8__halfvec_hnsw_and_facet_materialized_views.sql` (`CL-PPR-SQL-005`) + `.sql.conf`, `ErrorCode.java` (`CONFLICT 409`)
- **Backend 수직 슬라이스:** `JdbcPaperVectorSearchAdapter` (`CL-PPR-AOU-003`), `RefreshMaterializedViewsUseCase` (`CL-PPR-PIN-003`), `MaterializedViewRefreshPort` (`CL-PPR-POU-004`), `JdbcMaterializedViewRefreshAdapter` (`CL-PPR-AOU-005`, Advisory Lock), `RefreshMaterializedViewsHandler` (`CL-PPR-APP-003`), `MaterializedViewAdminController` (`CL-PPR-AIN-004`)
- **API 계약 & 테스트:** `docs/api/openapi.yaml` (`POST /api/v1/admin/views/refresh`), `FlywayMigrationIntegrationTest`, `PaperHybridSearchAndExp07IntegrationTest`, `MaterializedViewRefreshIntegrationTest`
- **ETL / 벤치마크 스크립트:** `scripts/etl/extract_openalex_s3.py`, `load_postgres_copy.sh`, `test_etl_pipeline.py`, `export_demo_subset.sh`, `run_exp08_scaleup.py`, `benchmarks/sql/exp08_scaleup_benchmark.sql`
- **문서 / ADR:** [`2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md`](../benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md), [`ADR-010`](../adr/010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md), `ADR-001/006/009` 500K 보정 추기, `EXPERIMENTS_MATRIX.md`, `WORK_DASHBOARD.md` (`25차`)

## 4. 검증 및 수치 (Zero-Trust Audit #1)
- **거버넌스·인덱스:** `index_codebase.py --sync && validate_code_rules.py --strict && index_codebase.py --check` → **`189/189`, 위반 `0건`, 드리프트 `0건`**
- **Backend 클린 빌드·테스트:** `./gradlew -p backend clean bootJar test --no-daemon` → **`BUILD SUCCESSFUL in 32s`**, **`25 suites / 87 passed / 0 failed / 0 skipped`**, 단일 `app.jar` (`66M`)
- **Frontend 검증:** `typecheck && lint && test && build` → **`8 files / 18 passed`**, `CSS 23.21 kB`, `JS 435.26 kB`
- **ETL 오프라인 단위 테스트:** `python3 -m unittest scripts/etl/test_etl_pipeline.py -v` → **`3/3 passed` (`0.385s`)**
- **시크릿·H2·볼륨 위생:** 시크릿 `0건`, 코드 내 H2 `0건`, `citelens` 데모 DB **`333|333|3` 보존**, `docker compose --profile app down` (`-v` 미사용, `citelens_pg_data` 보존)
- **핵심 정량 지표 (`EXP-08` @ `500,000`편):**
  | 측정 항목 | Before | After | 비고 |
  | --- | --- | --- | --- |
  | `HNSW` 인덱스 크기 / 빌드 (`1GB` `m_w_m`) | `1,829.86 MB` / `195.03s` (스필) | **`915.02 MB` / `70.79s`** (스필 `0`) | **`-50.0%`, `2.76×`** |
  | `fwci >= 50` 오버필터링 반환 / `Recall@10` | `1/10` / `0.10` (`off`) | **`10/10` / `0.90`** (`relaxed_order`) | `8.887ms`, `hit=3,574` |
  | `FORWARD` 3홉 (허브 `3,150`) | `29.116 ms` / `hit=9,552` (`Sort`) | **`19.925 ms` / `hit=332`** (`IOS`) | **`hit -96.5%`, `Heap Fetches: 0`** |
  | `500K` 패싯 집계 | `199.179 ms` (live `GROUP BY`) | **`0.131 ms`** (`MV`) | **`1,520.5×`** (리프레시 `392.8ms`) |
  | Neon 데모 서브셋 (`export_demo_subset.sh`) | `1,024 MiB` 한도 | 압축 **`1.01 MiB`** / 복원 `14.31 MiB` | `1.4%` 점유 |
  | 인덱스 무결성 / 고아 간선 | — | **`indisvalid=0` / `orphan=0`** | `M-01`, `M-02` 통과 |

## 5. 다음 작업 (Next Step)
- [ ] **`Stage 3 (v2.2)`:** `V9` `citation_contexts`·`citation_stance` (`M-03` 상한), `MainPathAnalyzer` (SPC), `RelatedWorks` (Co-citation/Coupling), `RetractionBlastRadius`, Evidence Jump Drawer (`NFR-07` `<=4문장/1,200자`), `App.tsx` 사전 분리(`AppHeader`, `useUrlDeepLink`).

## 6. 문서 톤 및 단계 표기 표준화 (후속 반영)
- 시간 의존적 라벨을 **`Stage 1`~`Stage 8`** 체계로 통일하고, 모든 규칙·문서·ADR·개발 일지에서 특정 평가/지원 목적 표현 및 타 프로젝트 비교 문구를 제거해 자연스러운 기술 프로젝트 서술로 정비함.
- 디렉터리/파일 정비: `docs/interview/` → `docs/architecture/`, `.agents/rules/portfolio-evidence-and-perf.md` → `.agents/rules/engineering-evidence-and-perf.md`, `devlog 08`/`10` 파일명 갱신.
