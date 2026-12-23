# [2026-12-23-05] Stage A — 분야 프로파일 · 동료심사 판정 엔진 · `V5` Partial Index · 다중 행 Bulk Upsert

- **작성일:** 2026-12-23
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 버전 / 마일스톤:** `v1.1` 선행 Stage A
- **관련 요구사항:** `FR-101`, `FR-102`, `FR-302`(스키마), `FR-401`(무결성 가드), `NFR-01`, `NFR-03`, `NFR-04`
- **관련 ADR / 벤치마크:** [`ADR-007`](../adr/007-hub-and-spoke-domain-enrichment-and-local-catalogs.md), [`ADR-008`](../adr/008-soft-classification-peer-review-and-partial-index.md), [`2026-12-23-02-exp01b-exp06-stage-a.md`](../benchmarks/2026-12-23-02-exp01b-exp06-stage-a.md)

---

## 1. 작업 목표
- 사용자가 제기한 핵심 도메인 문제(**분야별 전문 DB 분리 + 동료심사 미통과 논문 차단 + 의미 있는 논문 서치 고도화**)를 바탕으로 실제 학술 API(OpenAlex, Crossref/Retraction Watch, DOAJ, DBLP, ICORE, Europe PMC)의 6대 함정을 조사해 `SRS v0.4` / `ADR-007~008` / `OpenAPI 0.4.0`을 확정한다.
- Flyway `V5` 마이그레이션, 다중 신호 `PeerReviewStatusClassifier`, `OpenAlex` `locations[]` 전수 순회, 로컬 무료 권위 사전(`Retraction Watch`, `DOAJ`, `ICORE`), `lens` 무결성 가드, 프론트엔드 신뢰성 UI를 구현한다.
- 이전 감사에서 식별된 **`F-10`**(`EXP-06` 단건 `RETURNING id` 병목)과 **`F-12`**(`PaperLens` 순수 단위 테스트 부재)를 동시에 해소하고, **`EXP-01B`**(전체 vs Partial Index) 실측과 7대 Zero-Trust 감사를 통과한다.

## 2. 채팅 Q&A 및 가설 기반 엔지니어링 로그
1. **[학술 DB 6대 도메인 함정 조사 및 아키텍처 진화]**
   - `primary_location`만 보면 arXiv에 머무른 NeurIPS/ICML/ICLR 정식 논문이 오탈락됨 → `locations[]` 전체 순회(`OpenAlexWorkMapper`).
   - OpenAlex `is_retracted` 이진 플래그가 우려 표명(`Expression of concern`)까지 과분류함 → Retraction Watch CSV 세부 `RetractionNature` 우선 판정으로 `CONCERN_FLAGGED` 분리.
   - `paratext`/`erratum`/`editorial`/`letter` 노이즈 및 메인 학회 vs 워크숍 혼재 → `DocumentType` 분리 및 `venue-dictionary.json` `1.1.0`(`coreRank`, `workshopKeywords`).
   - 분야 간 원시 인용수 왜곡 → `fwci`·`cited_by_percentile_year` 적재 및 `PaperSortBy.FWCI`.
   - 어휘 불일치 → `topics` 배열/OpenAlex 4계층 매핑 즉시 적용 + `v2.0` `pgvector`(`Gemini Embedding 2`) RRF(`EXP-07`) 로드맵화.
   - 프리프린트 물리 삭제 시 인용 트리 단절 → Soft Classification + PostgreSQL Partial Index(`ADR-008`).
2. **[`PreToolUse` 훅 250줄 상한 차단 — `OpenAlexWorkMapper`]**
   - **관측:** 초기 작성본(259줄, 수정 후 251줄)이 `pre_write_guard.py`에 의해 `deny` 차단됨.
   - **조치:** 중복 줄바꿈·와일드카드 정리 후 명시적 import로 재작성해 250줄 미만 통과.
3. **[`validate_code_rules.py --strict` 의존성 드리프트 8건]**
   - **원인:** `OpenAlexWorkMapper`의 `import com.citelens.paper.domain.*;` 와일드카드로 미사용 `CL-PPR-DOM-007/008/009/010/013`이 감지되었고, `RetractionWatchCatalogAdapter`/`DoajCatalogAdapter`에 `CL-PPR-DOM-015`(`TrustSignals`)가 누락됨.
   - **조치:** 명시적 import 전환 + `@citelens-depends-on` 동기화 → 위반 `0건` (`84/84`).
4. **[컴파일 및 테스트 수정 3건]**
   - `JdbcBulkPaperUpsertAdapter`: `rs -> map.put(...)` 람다 오버로드 모호성 → 블록 람다(`void`) 전환.
   - `PaperLensUnitTest`: `VerificationStatus`가 `sealed interface`이므로 `Verified`/`OmittedUnverified` 인스턴스 및 범위 검증으로 수정.
   - `PaperSearchAndExp01IntegrationTest`: 시드 `i % 10 == 0`(`retrieval`)과 `i % 5 == 0`(`BIOMED_HEALTH`)이 겹쳐 `CS_AI` `retrieval`이 0건으로 생성됨 → 서로소(`i % 7 == 0`)로 수정해 214건 정상 히트 검증.

## 3. 구현 및 변경 내역
- **문서·계약:** [`프로젝트기획.md`](../프로젝트기획.md)(`v0.4`), [`ADR-007`](../adr/007-hub-and-spoke-domain-enrichment-and-local-catalogs.md), [`ADR-008`](../adr/008-soft-classification-peer-review-and-partial-index.md), [`EXPERIMENTS_MATRIX.md`](../benchmarks/EXPERIMENTS_MATRIX.md), [`openapi.yaml`](../api/openapi.yaml)(`0.4.0-stage-a`)
- **DB·사전:** [`V5__add_domain_profiles_peer_review_and_integrity.sql`](../../backend/src/main/resources/db/migration/V5__add_domain_profiles_peer_review_and_integrity.sql)(`CL-PPR-SQL-002`), `venue-dictionary.json`(`1.1.0`), `retraction-watch-sample.csv`, `doaj-journals-sample.csv`
- **신규 프로덕션 12개 (`84/84` 컴포넌트 인덱싱 완료):**
  - `paper/domain`: `DomainProfile`(`012`), `DocumentType`(`013`), `ReviewStatus`(`014`), `TrustSignals`(`015`), `PaperIntegrityMetadata`(`016`), `PeerReviewStatusClassifier`(`017`)
  - `ingestion`: `PaperEnrichmentPort`(`POU-003`), `OpenAlexWorkMapper`(`AOU-004`), `PaperSqlBatchBinder`(`AOU-005`), `RetractionWatchCatalogAdapter`(`AOU-006`), `DoajCatalogAdapter`(`AOU-007`)
  - `migration`: `V5` (`CL-PPR-SQL-002`)
- **기존 수정:** `ErrorCode`(`INVALID_REQUEST`), `ExternalIdType`, `PaperSortBy`, `VenueClassifier`, `PaperDomainConfig`, `NormalizedPaperDraft`, `PaperFilterCriteria`, `PaperSummaryView`, `SearchPapersQueryHandler`, `JdbcPaperSearchAdapter`, `PaperSearchResponseDto`, `PaperSearchController`, `PaperAbstractSnapshot`, `JdbcPaperLensAdapter`, `ExtractAbstractLensHandler`, `OpenAlexBatchAdapter`, `JdbcBulkPaperUpsertAdapter`, `IngestSeedCorpusHandler`, Frontend `paper/{model,api,hooks,components}` + 테스트
- **신규/보강 테스트:** `PaperLensUnitTest`(`F-12` 해결), `PaperDomainUnitTest`(8 tests), `FlywayMigrationIntegrationTest`(V5 컬럼·인덱스), `GeminiLensWireMockIntegrationTest`(`RETRACTED`/`PREPRINT` 차단), `PaperSearchAndExp01IntegrationTest`(`EXP-01B`), `IngestionAndExp06IntegrationTest`(`EXP-06` 동등 비교)

## 4. 검증 및 수치 (7대 Zero-Trust Stage-Gate Audit)

| 감사 항목 | 검증 결과 | 핵심 수치 / 비고 |
| --- | --- | --- |
| 1. 클린 빌드 · 패키징 | **PASS** | `Gradle 8.11.1` `clean bootJar test --no-daemon` (`26s`, 경고 `0건`), 단일 `app.jar` (`67,823,730 B`), Frontend `dist/assets/index-DSUmrTC_.js 154.94 kB / gzip 50.55 kB` |
| 2. 실런타임 · 실DB · 실캐시 | **PASS** | `Testcontainers` PostgreSQL `16.16` + Redis `7-alpine` + `WireMock` (`Swap: 0B`), Backend **40/40**, Frontend **4 files / 7 tests (`903ms`)** |
| 3. 이중 아키텍처 게이트 | **PASS** | `ArchUnit` **10/10** + `validate_code_rules.py --strict` + `index_codebase.py --check` (위반 `0건`, 등록 `84/84`) |
| 4. OpenAPI · 스키마 계약 | **PASS** | `openapi.yaml` `0.4.0-stage-a` (`DomainProfile`, `ReviewStatus`, `DocumentType`, `FWCI`, `peerReviewedOnly`, `excludedPreprintCount`, `retractedAncestorCount`) 일치 |
| 5. 보안 · 시크릿 · 안티패턴 | **PASS** | H2 `0건`, Gemini 키 패턴 `0건`, TS `any` `0건`, `adapter/in` `@Transactional` `0건`, `RETRACTED`/`PREPRINT` LLM 호출 `0회` 실증 |
| 6. 핵심 경로 테스트 | **PASS** | `F-12` 해소: `CL-LNS-DOM-004`/`005` 테스트 연결(`0 → 1`), `CL-PPR-DOM-012`/`013`/`014` 연결 |
| 7. 증거 기록 · Git 위생 | **PASS** | `.env`, `backend/bin/`, `docs/chat-raw/` 미포함, `EXP-01B`/`06` 리포트 및 `WORK_DASHBOARD.md` 갱신 완료 |

- **`EXP-01B`:** `full_fts=1,802,240B → partial_fts=835,584B (-53.6%)`, `full_btree=835,584B → partial_btree=417,792B (-50.0%)`, `shared hit 556 → 253 (-54.5%)`, `Execution 1.685 → 0.536 ms (-68.2%)`
- **`EXP-06` (`F-10` 해결):** `single_insert_1000=721ms (1,387.0 rows/s)` → `multi_row_batch_1000=186ms (5,376.3 rows/s)` (**3.88× 가속**, `replay_dupes=0`)

## 5. 다음 작업 (Next Step)
- [ ] Stage B (`v1.1`): `FR-201~203`(`gemini-3.5-flash-lite` + Filter AST + 제외 건수 Dry-Run 캐시/`statement_timeout` + 자동 완화), `FR-301~302`(`WITH RECURSIVE ... CYCLE` + `LATERAL` + 철회/우려 오염 경고 + React Flow), `FR-501`(Redis Lua Rate Limit + DBLP Spoke + 예산 가드)
- [ ] Stage C (`v1.2`): `FR-402`(GROBID + `EvidenceVerifier`), `FR-502`(Outbox + Short-Lock/Lease + DLQ), `BIOMED_HEALTH`(`Europe PMC` + MeSH + JATS XML) 플러그인
- [ ] Stage D (`v2.0`): `pgvector` + `Gemini Embedding 2` RRF(`EXP-07`), 5만 편+ 확장, HikariCP/Cloud Run 동시성 튜닝(`EXP-04`)
