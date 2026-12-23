# [2026-12-23-03] `v1.0` 핵심 기능(`FR-102` · `FR-101` · `FR-401`) 구현, `EXP-01`/`EXP-06` Baseline 및 Zero-Trust 감사

- **작성일:** 2026-12-23
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 버전 / 마일스톤:** `v1.0` 핵심 기능
- **관련 요구사항:** `FR-101`, `FR-102`, `FR-401` (초록 Baseline), `NFR-01`, `NFR-03`, `NFR-05`, `NFR-06`
- **관련 ADR / 벤치마크:** [`ADR-001`](../adr/001-single-postgresql-unified-store.md), [`ADR-002`](../adr/002-academic-api-acl-batch-and-idempotent-ingestion.md), [`ADR-003`](../adr/003-outbox-async-author-lens-separation.md), [`ADR-005`](../adr/005-sentence-anchor-evidence-verification.md), [`2026-12-23-01-exp01-exp06-v1-baseline.md`](../benchmarks/2026-12-23-01-exp01-exp06-v1-baseline.md)

---

## 1. 작업 목표
- `v1.0` 스캐폴딩 커밋(`ee87c93`) 이후 승인된 수직 슬라이스 계획에 따라:
  1. **`FR-102` (`paper/domain` + `ingestion`):** OpenAlex + arXiv ACL, 정규화 병합(arXiv/DOI/OpenAlex), 일일 예산 하드캡(`$0.95`), JDBC Batch `ON CONFLICT` 멱등 적재, 시드 논문 60편(`benchmarks/seed/seed-60-papers.json`).
  2. **`FR-101` (`paper` 검색):** 복합 고급 필터 + Keyset 커서 페이징(`GET /api/v1/papers`).
  3. **`FR-401` (`lens` 초록 Baseline):** `gemini-helium` (`x-goog-api-key` 헤더, `responseJsonSchema`, `thinkingLevel: low`) 5축 관점 추출(`GET /api/v1/papers/{paperId}/lens`, `POST /api/v1/papers/{paperId}/lens/jobs`) — 외부 LLM 호출을 `@Transactional` 밖으로 격리하고 멱등성 보장.
  4. **최소 UI (`frontend/src/features/{paper,lens}/`):** 검색·관점 패널 연동 및 Vitest 테스트.
  5. **실측 & Zero-Trust 감사:** `Testcontainers`(PostgreSQL 16 + Redis 7) + `WireMock` 기반 `EXP-01`/`EXP-06` Baseline 실측 및 7대 Zero-Trust Stage-Gate Audit 통과.

## 2. 채팅 Q&A 및 가설 기반 엔지니어링 로그
1. **[`PreToolUse` 훅의 250줄 하드 상한 차단 — `JdbcBulkPaperUpsertAdapter`]**
   - **관측:** 초기 작성본(285줄)이 `pre_write_guard.py`에 의해 저장 직전 `deny` 차단됨.
   - **수정:** 미사용 중복 SQL 상수(`UPDATE_PAPER_SQL` 구버전) 제거 및 헬퍼 정리로 **242줄**까지 축소해 훅 통과.
2. **[`JdbcTemplate.queryForObject(PreparedStatementCreator, ...)` 컴파일 오류]**
   - **원인:** Spring `JdbcTemplate`에 해당 오버로드가 존재하지 않아 `:compileJava` 실패.
   - **수정:** `List<Long> ids = jdbcTemplate.query(con -> ..., (rs, rn) -> rs.getLong(1)); return ids.get(0);`로 교체해 클린 컴파일 및 `bootJar` 통과.
3. **[`GeminiLensWireMockIntegrationTest` 정적 import 충돌 및 비결정적 JSON 키 순서(`F-09`)]**
   - **가설:** `GeminiLensAdapter`가 `x-goog-api-key` 헤더, `responseJsonSchema`, `thinkingLevel: "low"`를 포함해 호출하고 반복 호출 시 멱등적으로 `DONE` 레코드를 반환한다.
   - **실패 1 (컴파일):** `WireMock.post`와 `MockMvcRequestBuilders.post` 정적 import 충돌 → `WireMock.post(...)` 정규화로 해결.
   - **실패 2 (런타임 502):** 첫 `clean bootJar test`에서 33/34 통과, `extractsPersistsAndDeduplicatesRepeatedCalls()`만 `502` 실패. 원인 분석 결과 `GeminiLensAdapter`가 `Map.of(...)`를 사용해 JVM마다 JSON 키 직렬화 순서가 비결정적이었고, 테스트의 정규식 `.*"responseJsonSchema".*"thinkingLevel".*`가 불일치해 WireMock이 404를 반환(`RestClientException` → `502 EXTERNAL_LLM_ERROR`)함.
   - **수정:** 테스트 매처를 키 순서에 무관한 JSONPath(`matchingJsonPath("$.generationConfig.responseJsonSchema")` + `matchingJsonPath("$.generationConfig.thinkingConfig.thinkingLevel", equalTo("low"))`)로 교체 → **34/34 전건 통과**.
4. **[`EXP-06` 가설 반증 — 정직한 병목 발견 (`F-10`)]**
   - **관측:** `single_insert_1000=243ms (4,115.2 rows/s)` vs `batch_upsert_1000=393ms (2,544.5 rows/s)` (`replay_dupes=0`).
   - **원인:** (a) 기준선 `single_insert_1000`은 `papers` 4컬럼만 넣어 별칭·간선·`tsvector` 생성 비용이 빠졌고, (b) `JdbcBulkPaperUpsertAdapter.insertPaper()`가 신규 논문마다 `INSERT ... RETURNING id`를 1건씩 개별 왕복(1,000 round-trips)함.
   - **후속 조치:** 멱등성은 완벽(`0건`)하며, `v1.1`/`v1.2`에서 동등 기준선 재설계 + 다중 행 `INSERT ... RETURNING` 또는 스테이징 `COPY` 최적화로 재측정 예정([벤치마크 리포트](../benchmarks/2026-12-23-01-exp01-exp06-v1-baseline.md) §6).
5. **[`EXP-01` 소규모 힙 선택도 특성 확인]**
   - **관측:** 5,000편 실 PostgreSQL 16에서 `Execution Time` **`2.202 ms → 0.322 ms` (6.8× 단축)**, `Planning Time` **`0.487 ms → 0.123 ms`**, 정렬 메모리 **`91 kB → 30 kB` (-67.0%)**. 단, 힙이 218페이지로 작고 `TOP_CONF & year>=2020` 선택도가 12.5%여서 `shared hit`는 `218 → 226`(+8 인덱스 블록). `v1.1`에서 10만 편+ 확장 후 재측정 예정.
6. **[보안/트랜잭션 및 High Fan-In 테스트 커버리지 감사 (`F-11`, `F-12`)]**
   - **확인:** `GeminiLensAdapter`는 API 키를 `x-goog-api-key` 헤더로만 전송하며 오류 응답에 키가 노출되지 않음을 WireMock 429 테스트로 실증. `ExtractAbstractLensHandler`는 외부 LLM 호출을 `@Transactional` 밖에 둠.
   - **참고 (`F-12`):** `DEPENDENCY_GRAPH.md`의 `CL-LNS-DOM-004`/`005`/`CL-LNS-PIN-002`/`CL-PPR-DOM-010`가 정적 import 매칭 기준 `0`으로 표시됨(실제로는 `MockMvc` 통합 테스트로 E2E 검증됨). `v1.1`/`v1.2`에서 `PaperLens` 순수 단위 테스트 추가 권장.

7. **[단계별 커밋·푸시 원칙 제정 및 `origin/main` 안전 보관]**
   - **사용자 요청:** 롤백과 대응을 위해 `v1.0` 변경분을 커밋·푸시하고, 앞으로도 항상 커밋·푸시로 안전 보관할 것.
   - **조치:** 기능 커밋(`2ffa540`)과 거버넌스 커밋(`5c8da73`, [GEMINI.md](../../GEMINI.md#L7) 단계별 커밋·푸시 원칙 추가)을 분리 생성해 개별 롤백이 가능하게 했으며, `.githooks/pre-commit` 통과 후 `origin/main`에 푸시(`660e1aa..5c8da73`, 기존 미푸시 `ee87c93` 포함)함.

## 3. 구현 및 변경 내역
- **공통 수정:**
  - [`ErrorCode.java`](../../backend/src/main/java/com/citelens/shared/domain/ErrorCode.java) (`EXTERNAL_LLM_ERROR`, `EXTERNAL_SOURCE_ERROR` 추가) + [`CL-SHR-DOM-002.md`](../code-map/modules/shared/CL-SHR-DOM-002.md)
  - [`httpClient.ts`](../../frontend/src/shared/api/httpClient.ts) (`apiPostJson<T>` 추가) + [`CL-SHR-API-001.md`](../code-map/modules/shared/CL-SHR-API-001.md)
  - [`App.tsx`](../../frontend/src/App.tsx) (`PaperSearchPanel` + `PaperLensPanel` 합성)
  - [`seed-60-papers.json`](../../benchmarks/seed/seed-60-papers.json) (60편 확장)
- **신규 프로덕션 슬라이스 (총 등록 컴포넌트 `72개`, 1:1 문서 카드 51장 추가):**
  - `paper` (`FR-101`, `FR-102`): 도메인 11개(`Doi`, `ArxivId`, `ExternalIdType`, `VenueTier`, `VenueClassifier`, `CitationAccelerationCalculator`, `PaperSortBy`, `KeysetCursor`, `PaperFilterCriteria`, `PaperSummaryView`, `NormalizedPaperDraft`), `PaperDomainConfig`, 검색 `PIN`/`POU`/`APP`/`AOU`/`AIN` 6개, UI `api`/`hooks`/`components` 3개.
  - `ingestion` (`FR-102`): 도메인 2개(`IngestionSummary`, `DailyBudgetTracker`), `PIN`/`POU` 3개, `IngestSeedCorpusHandler`, 어댑터 3개(`JdbcBulkPaperUpsertAdapter`, `OpenAlexBatchAdapter`, `ArxivMetadataAdapter`), `IngestionConfig`, `_FEATURE.md`.
  - `lens` (`FR-401`): 도메인 5개(`LensAxisType`, `VerificationStatus`, `PromptVersion`, `PaperLens`, `PaperAbstractSnapshot`), `PIN`/`POU` 5개, 핸들러 2개(`GetPaperLensHandler`, `ExtractAbstractLensHandler`), 어댑터 2개(`JdbcPaperLensAdapter`, `GeminiLensAdapter`), `AIN` 3개, UI `api`/`hooks`/`components` 3개.
- **신규 테스트 파일:**
  - Backend: `PaperDomainUnitTest`, `DailyBudgetTrackerUnitTest`, `IngestionAndExp06IntegrationTest`, `PaperSearchAndExp01IntegrationTest`, `GeminiLensWireMockIntegrationTest`
  - Frontend: `PaperSearchPanel.test.tsx`, `PaperLensPanel.test.tsx`

## 4. 검증 및 수치 (7대 Zero-Trust Stage-Gate Audit)

| 감사 항목 | 검증 명령 / 근거 | 결과 |
| --- | --- | --- |
| 1. 클린 빌드 · 패키징 | `clean bootJar test --no-daemon` (Gradle `8.11.1`, 경고 `0건`), `backend/build/libs/app.jar` (`67,788,009 B`, `-plain.jar` 없음), Frontend `typecheck && lint && test && build` | **PASS** (`dist/assets/index-BYR88OKN.js 152.62 kB / gzip 49.81 kB`) |
| 2. 실런타임 · 실DB · 실캐시 | `Testcontainers` PostgreSQL `16.16` + Redis `7-alpine` + `WireMock` (`Swap: 0B`) | **PASS** (`34/34` Backend, `4 files / 6 tests` Frontend) |
| 3. 이중 아키텍처 게이트 | `ArchUnit` (`10/10`) + `validate_code_rules.py --strict` + `index_codebase.py --check` | **PASS** (위반 `0건`, 등록 `72/72`) |
| 4. OpenAPI · 스키마 계약 | `openapi.yaml` `7 paths` vs 실제 컨트롤러 3종(`GET /system/meta`, `GET /papers`, `GET /papers/{paperId}/lens`, `POST /papers/{paperId}/lens/jobs`) DTO 1:1 대조 | **PASS** (`PaperSearchResponse`, `PaperLensResponse`, `AnalysisJobResponse` 일치) |
| 5. 보안 · 시크릿 · 안티패턴 | `backend/src`, `frontend/src`, `benchmarks`, `.github` 스캔: H2 `0건`, 실 API 키/시크릿 `0건`, TS `any` `0건`, SQL 입력 문자열 연결 `0건`, LLM 구간 `@Transactional` `0건`, API 키 비노출(WireMock 429) 확인 | **PASS** |
| 6. 핵심 경로 테스트 | High Fan-In 표 점검: `paper`/`ingestion`/`shared` 단위·통합 테스트 연결, `lens` HTTP/WireMock E2E 검증 (`F-12` 후속 단위 테스트 권장) | **PASS (후속 개선 기록)** |
| 7. 증거 기록 · Git 위생 | `.env` 미노출, `backend/bin/` 미포함, `docs/benchmarks/2026-12-23-01-exp01-exp06-v1-baseline.md`, `WORK_DASHBOARD.md` 갱신 | **PASS** |

- **정량 기준선 요약:**
  - `EXP-01`: `2.202 ms → 0.322 ms` (`-85.4%`), Planning `0.487 ms → 0.123 ms`, Sort Memory `91 kB → 30 kB`, `Rows Removed` `4,500 → 500`, `shared hit` `218 → 226`
  - `EXP-06`: `single_insert_1000=243ms (4,115.2 rows/s)` vs `batch_upsert_1000=393ms (2,544.5 rows/s)`, `replay_dupes=0`

## 5. 다음 작업 (Next Step)
- [x] `v1.0` 핵심 기능 커밋(`2ffa540`) 및 `GEMINI.md` 커밋·푸시 원칙 반영(`5c8da73`) → `origin/main` 푸시 완료 (`660e1aa..5c8da73`)
- [ ] `v1.1` 착수: `EXP-06` 동등 기준선 & 다중 행 `INSERT ... RETURNING` / `COPY` 개선, `FR-201~203`(자연어 필터 프리셋 `gemini-3.5-flash-lite` + Dry-Run + 자동 완화), `FR-301~302`(`WITH RECURSIVE ... CYCLE` 2단계 가지치기 + 읽기 순서 DAG), `FR-501`(중앙 Rate Limit + Snowball 스케줄러)
- [ ] `PaperLens` 도메인 불변식 순수 단위 테스트 보강(`F-12`)
