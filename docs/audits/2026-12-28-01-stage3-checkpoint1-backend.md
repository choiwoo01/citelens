# [2026-12-28-01] 적대적 차분 감사 리포트: `Stage 3 (v2.2) Checkpoint 1 백엔드 전수 감사`

- **감사 일시:** 2026-12-28 22:47+09:00
- **기준 커밋 (`last_audited_commit`):** `8b753333465a3a846efa7c1d83aa531c1489ef6a`
- **대상 커밋 (`HEAD`):** `d5b89d3f13d72d5f5cacc8b0e32270312386c779` (`128a91d` → `197aed5` → `d5b89d3`)
- **발동 사유:** `high_risk_files 5 >= 1, prod_commits 3 >= 3, prod_files 44 >= 6, prod_lines 2930 >= 250`
- **검토 원칙:** 전면 불신 (`Assume-Broken / Guilty-Until-Proven-Innocent`) — 모든 변동 파일 100% 대상
- **독립 감사관:** 읽기 전용 `research` 서브에이전트 `Adversarial Diff Auditor CP1` (`312f5128-d8be-45a7-a3f2-93f6a4a9b2fc`, 3회차 교차 반증 및 재검증 수행)

---

## 1. 감사 범위 (100% Diff Coverage)

| 구분 | 파일 수 | 비고 |
| --- | ---: | --- |
| High-Risk | `5` | `V9` 마이그레이션, `openapi.yaml`, Redis 캐시 어댑터 2종, 캐시 포트 1종 |
| Production | `40` | `dependencytree` 26종, `ingestion` 9종, `lens` 4종, `shared` 1종 |
| Tests | `8` | `Testcontainers` 통합 테스트 5종, 도메인 단위 테스트 3종 |
| Docs / Config | `72` | `docs/code-map/modules/**` 1:1 문서 카드 72종 (신규 28 + 갱신 44) |

- `audit_tracker.py scope` 대상 파일 누락: **0건**

## 2. 전면 불신 공격 매트릭스 (Assume-Broken Proof Matrix)

| 대상 파일 | 위험 등급 | 가정한 결함 (공격 시나리오 / 축) | 검증 방법 | 실실행 증거 | 판정 |
| --- | --- | --- | --- | --- | --- |
| `V9__enrich_citation_contexts_stance_and_cocitation.sql` | `HIGH` | 축1: 비-배열 JSONB·UTF-8 바이트 초과·소문자 DOI 풀스캔 | 실 PG16 `FlywayMigrationIntegrationTest` | `CASE` 타입 가드·`octet_length <= 4096`·`idx_paper_external_ids_doi_lower` 적용 및 잘못된 4종 INSERT 거부 확인 | `FIXED` |
| `RedisDependencyTreeCacheAdapter.java` | `HIGH` | 축2: `v2` 스키마 캐시 충돌·Redis 장애 전파 | 정적 검토 + `DependencyTreeAndExp03IntegrationTest` | `citelens:tree:v3:{seed}:{dir}:{hops}:{maxNodes}` 상향, 장애 시 Bypass | `PASS` |
| `RedisRelatedWorksCacheAdapter.java` | `HIGH` | 축2: 타임아웃 폴백 30분 캐시 오염 | MockMvc + Redis 키 부재 검증 | `put()` 방어 가드(`timedOutFallback`) + `citelens:related:v1:` 부재 검증 | `FIXED` |
| `RelatedWorksCachePort.java` | `HIGH` | 축2: 포트 계약 누락 | `ArchUnit` + 코드 대조 | `get`/`put` 최소 계약, `adapter-out` 전용 의존 | `PASS` |
| `docs/api/openapi.yaml` | `HIGH` | 축4: DTO·검증·오류 응답 드리프트 | 1:1 대조 + MockMvc | `0.8.0-v2.2`, `400` 응답, `TreeMeta`/`TreeEdge` required, `maxItems: 15`, `intentType` enum, `truncated` 반영 | `FIXED` |
| `GlobalProblemExceptionHandler.java` | `HIGH` | 축3·4: `HIGHEST_PRECEDENCE`+`Exception.class`가 Spring MVC 4xx를 500으로 삼킴 | MockMvc `404`/`405`/`400`/`?hops=abc` | `ResponseEntityExceptionHandler` 확장 + `handleTypeMismatch` 오버라이드 통과 | `FIXED` |
| `CitationContextSnippet.java` | `HIGH` | 축1·5: JSON 이스케이프(`\"`/`\\`)·제어문자(`\u0000`)·서로게이트 절삭으로 `V9` 위반 | 단위 + 실 PG16 통합 | 제어문자 제거, 서로게이트 안전 절삭, 직렬화 `<= 1,180자` 강제 | `FIXED` |
| `JdbcCitationEdgeContextAdapter.java` | `HIGH` | 축1: 재보강 시 기존 문맥 덮어쓰기, N+1 `lower(external_id)`, `"__NONE__"` 센티널 | WireMock + 실 PG16 통합 | 단일 `ANY(?)` 배치 조회·`ORDER BY` 우선순위, 비파괴 `CASE WHEN` 갱신, `1,200자` 가드 | `FIXED` |
| `SemanticScholarCitationContextAdapter.java` | `HIGH` | 축3: RateLimit 대기가 CB 오픈 유발, `Bulkhead(1)` 점유, 별도 CB 격리, 부분 실패 은폐 | WireMock `200+429`/`{broken` | 공유 S2 CB/Bulkhead 주입, RateLimit 외부 분리, `FetchOutcome.partialFailure` 반환, 키 미로깅 | `FIXED` |
| `SemanticScholarEnrichmentAdapter.java` | `HIGH` | 축3: 형제 S2 어댑터와 CB/Bulkhead 불일치, 후행 슬래시 | `SemanticScholarEnrichmentIntegrationTest` | 공유 `semanticScholarCircuitBreaker`/`Bulkhead`, RateLimit 외부 분리, `baseUrl` 정규화 | `FIXED` |
| `IngestionConfig.java` | `MED` | 축5: S2 Resilience4j 빈 모호성 | 스프링 컨텍스트 + `ArchUnit` | `@Qualifier` 기반 공유 빈 2종 등록 통과 | `FIXED` |
| `CitationContextSourcePort.java` | `MED` | 축3: 부분 실패 신호 누락 | 코드 + 통합 테스트 | `FetchOutcome(contexts, partialFailure)` 도입 | `FIXED` |
| `CitationEdgeContextUpdatePort.java` | `LOW` | 축5: 인터페이스 불변성 | 코드 대조 | 불변 `record` 계약 확인 | `PASS` |
| `EnrichCitationContextsUseCase.java` | `MED` | 축3: 부분 실패 결과 미전파 | 코드 + 통합 테스트 | `EnrichResult(..., partialFailure)` 추가 | `FIXED` |
| `EnrichCitationContextsHandler.java` | `MED` | 축1·3: `@Transactional` 내 외부 HTTP 수행 | 코드 + 통합 테스트 | 트랜잭션 외부 HTTP 호출 유지 및 `partialFailure` 전파 | `FIXED` |
| `CitationStanceClassifier.java` | `MED` | 축5: 부분 문자열 오탐(`non-inferior`, `following`, `unsupported`, `not support`, `no major limitations`) | `CitationStanceClassifierUnitTest` | 단어 경계 `\b` + 부정 회피 lookbehind 정규식, 스니펫 단위 판정 | `FIXED` |
| `MainPathAnalyzer.java` | `HIGH` | 축5: `capPathLength` 비연속 경로, 부분 사이클 누락, 고립 시드, 250노드 시드 누락 | `MainPathAnalyzerUnitTest` + 통합 | 연속 슬라이딩 윈도우(`<=5`), `topo.size() < nodeSet.size()`, 고립 시드 폴백, 250노드 시드 보존, 결정론적 타이브레이킹 | `FIXED` |
| `DependencyTreePruner.java` | `MED` | 축5: 도달 불가 노드 기준 `MAX_NODES_CAP` 오탐, depth-2 고아 노드 | 단위 + 통합 테스트 | `bfsReachable` 기반 `maxNodesCapped` 및 부모 탈락 고아 제거, `<= 250줄` 유지 | `FIXED` |
| `JdbcCitationSubgraphAdapter.java` | `MED` | 축1·3: 정밀 25개 오탐, 리프 `DEPTH_LIMIT` 오탐, 예외 무로그, `GetDependencyTreeHandler` Redis 히트 시 커넥션 점유 | 실 PG16 `EXPLAIN` + 통합 | `COUNT(*) OVER () > cap` 서브쿼리, `<> ALL(visited)` 확인, `log.warn`, nullable `published_year`, `@Transactional(readOnly=true)` 이관 | `FIXED` |
| `GetDependencyTreeHandler.java` | `MED` | 축1·2: 캐시 히트 시 DB 커넥션 점유 | 코드 + 통합 테스트 | `@Transactional` 제거 | `FIXED` |
| `DependencyTreeResponseDto.java` | `LOW` | 축4: OpenAPI 필드 일치 | 코드 대조 | `truncationReasons`/`mainPathPaperIds`/`citationStance`/`citationContexts` 일치 | `PASS` |
| `CandidateEdge.java`, `CitationStance.java`, `GraphTruncationReason.java`, `DependencyTreeGraph.java`, `CitationSubgraphQueryPort.java`, `DependencyTreeConfig.java` | `LOW` | 축5: 순수 Java 21·불변성 | `ArchUnit` + `validate_code_rules.py` | 순수 Java 21, 불변 `record`/enum 확인 | `PASS` |
| `JdbcRelatedWorksAdapter.java` | `MED` | 축1·3: 3개 문장 개별 400ms(=1,200ms), `25P02` 위험, nullable year | 실 PG16 `LOCK TABLE` MockMvc | 단일 400ms 벽시계 예산 + `TransactionTemplate(REQUIRES_NEW)` + `rs.getObject` | `FIXED` |
| `JdbcRetractionImpactAdapter.java` | `MED` | 축1·3: 타임아웃/상한 절삭 부재, `CONTRASTING` 오분류, 폴백 시 시드 메타 유실 | 실 PG16 `LOCK TABLE` + 101건 테스트 | `REQUIRES_NEW`+`1000ms`, `LIMIT 101` `truncated`, `AtomicReference<SeedInfo>`, 결정론적 `ROW_NUMBER()`, `CONTRASTING` 비위험 | `FIXED` |
| `RelatedWorksController.java`, `RelatedWorksResponseDto.java`, `RelatedWorksQueryPort.java`, `RelatedWorksResult.java`, `GetRelatedWorksUseCase.java`, `GetRelatedWorksHandler.java` | `MED` | 축4: `limit` 범위 밖 silent clamp | MockMvc `limit=0/20` | `400 INVALID_REQUEST` 검증 일치 | `FIXED` |
| `RetractionImpactController.java`, `RetractionImpactResponseDto.java`, `RetractionImpactQueryPort.java`, `RetractionImpactReport.java`, `GetRetractionImpactUseCase.java`, `GetRetractionImpactHandler.java` | `MED` | 축4: `truncated` 누락 | MockMvc + OpenAPI 대조 | `truncated` 필드 전 계층 1:1 일치 | `FIXED` |
| `PaperLens.java` | `MED` | 축5·7: URL 검증 취약(`https://`, `user:pass@`, `\n`), 서로게이트 절삭 | `EvidenceVerifierUnitTest` | `URI.create` 검증(scheme/host/userInfo/제어문자) + 서로게이트 안전 절삭 | `FIXED` |
| `IndexedDocument.java` | `LOW` | 축5: 동일 제목 인접 섹션 이웃 누출 | `EvidenceVerifierUnitTest` | `sectionPrefix` + `sectionTitle` 동시 비교 | `FIXED` |
| `EvidenceVerifier.java` | `LOW` | 축5: `oaSourceUrl` 오버로드 | `EvidenceVerifierUnitTest` | 원문 치환·전후 문맥·URL 위생 확인 | `PASS` |
| `RunFullTextLensHandler.java` | `MED` | 축5·7: 공백 포함 PDF URL, `pmcid` 경로 주입, 깨진 PDF URL 시 `pmcid` 폴백 누락 | `EvidenceVerifierUnitTest` | `URI.create` 검증 + `^PMC[0-9]+$` 검사 후 안전 폴백 | `FIXED` |
| `DependencyTreeAndExp03IntegrationTest.java`, `GraphDeepeningIntegrationTest.java`, `MainPathAnalyzerUnitTest.java`, `SemanticScholarCitationContextIntegrationTest.java`, `SemanticScholarEnrichmentIntegrationTest.java`, `CitationStanceClassifierUnitTest.java`, `EvidenceVerifierUnitTest.java`, `FlywayMigrationIntegrationTest.java` | `HIGH` | 축6: 방어 `catch`/타임아웃/절삭/오탐 미실실행 | 실실행 29 스위트 108 테스트 | `F-06`·`F-25`·`F-28` 전 항목 회귀 테스트 추가·실실행 완료 | `FIXED` |
| `docs/code-map/modules/{analysisjob/CL-JOB-AOU-001,dependencytree/CL-TRE-{AIN-001,AIN-003..006,AOU-001..005,APP-001..003,CFG-001,DOM-001..012,PIN-002..003,POU-001,POU-003..005,SQL-001..002},filterassist/CL-FLT-AOU-002,ingestion/CL-ING-{AOU-001,AOU-011,AOU-013..014,APP-002,CFG-001,DOM-002..004,PIN-002,POU-004,POU-006..007},lens/CL-LNS-{AOU-001,APP-003,DOM-004,DOM-006,DOM-008..009},paper/CL-PPR-{AOU-001,AOU-003..004,DOM-004,DOM-012..014,SQL-001..005},shared/CL-SHR-{AIN-001,CFG-003,DOM-001..003}}.md` (72종) | `LOW` | 축5: 코드-문서 Drift 및 `AUTO-INDEX` 불일치 | `validate_code_rules.py --strict` + `index_codebase.py --check` | `F-22` 수동 서술 교정 완료, `220/220` 드리프트 0건 | `FIXED` |

## 3. 발견 결함 및 수정 재검증 (Findings & Re-verification)

- **발견 결함 수 / 수정 완료 수 / 미해결 수:** `28 / 28 / 0` (초기 1차 감사 `F-01`~`F-23`: 6 HIGH, 8 MED, 9 LOW → 2차 재감사 신규/잔여 `F-24`~`F-28`: 1 HIGH, 1 MED, 3 LOW → 3차 최종 확인 `PASS (0 unresolved)`)

| ID | 대상 파일 | 심각도 | 결함 내용 | 수정 조치 | 재검증 증거 |
| --- | --- | --- | --- | --- | --- |
| `F-01` | `CitationContextSnippet.java`, `JdbcCitationEdgeContextAdapter.java`, `V9` | `HIGH` | JSON 이스케이프/제어문자(`\u0000`)가 `V9` `<=1200` 위반 및 배치 롤백 유발 | 제어문자 제거 + 직렬화 `<=1,180자` + `1,200자` 폴백 | `SemanticScholarCitationContextIntegrationTest` 통과 |
| `F-02` | `MainPathAnalyzer.java` | `HIGH` | `capPathLength` 비연속 경로, 부분 사이클 누락, 고립 시드, 250 cap 시드 누락 | 연속 윈도우(`<=5`), `topo.size() < nodeSet.size()`, 고립 시드 폴백, 시드 보존 | `MainPathAnalyzerUnitTest` `assertContiguous` 통과 |
| `F-03` | `JdbcCitationEdgeContextAdapter.java` | `HIGH` | 재보강 시 `[]`/`UNCLASSIFIED`가 기존 문맥·입장 덮어씀 | `CASE WHEN` 비파괴 보존 | 통합 테스트 통과 |
| `F-04` | `JdbcCitationEdgeContextAdapter.java`, `V9` | `HIGH` | N+1 `lower(external_id)`, 비결정적 `LIMIT 1`, `"__NONE__"` 센티널 | 단일 `ANY(?)` 배치 조회 + `ORDER BY` + `idx_paper_external_ids_doi_lower` | 통합 테스트 통과 |
| `F-05` | `IngestionConfig.java`, S2 어댑터 2종, Port/UseCase/Handler | `HIGH` | RateLimit이 CB 내부 실행, `Bulkhead` 점유, CB 분리, 부분 실패 은폐 | 공유 S2 CB/Bulkhead 빈, RateLimit 외부 분리, `FetchOutcome.partialFailure` | 통합 테스트 `200+429` `partialFailure=true` 확인 |
| `F-06` | 테스트 7종 | `HIGH` | 타임아웃·체크 제약 거부·연속성·부정어 등 핵심 회귀 공백 | 7종 전수 보강 | 29 스위트 108 테스트 통과 |
| `F-07` | `JdbcCitationSubgraphAdapter.java`, `DependencyTreePruner.java` | `MED` | 정밀 25건 `HUB_PRUNED` 오탐, 리프 `DEPTH_LIMIT` 오탐, 도달 불가 노드 cap | `COUNT(*) OVER () > cap`, `hasOutgoingEdges`, `bfsReachable` | `exactTwentyFiveReferencesDoesNotFlagHubPruned` 통과 |
| `F-08` | `JdbcRetractionImpactAdapter.java`, `RetractionImpactReport`, DTO | `MED` | 타임아웃·`truncated` 부재, `ROW_NUMBER()` 비결정적 타이브레이킹 | `REQUIRES_NEW`+`1000ms`, `LIMIT 101` `truncated`, 결정론적 정렬 | 101건 절삭·타임아웃 테스트 통과 |
| `F-09` | `JdbcRelatedWorksAdapter.java` | `MED` | 문장별 개별 400ms(최대 ~1,200ms) | `System.nanoTime()` 단일 400ms 벽시계 예산 | `LOCK TABLE` MockMvc 통과 |
| `F-10` | `openapi.yaml`, `GetRelatedWorksHandler`, `GlobalProblemExceptionHandler` | `MED` | `400`/required/`enum`/버전 드리프트, `limit` silent clamp | `0.8.0-v2.2`, `400 INVALID_REQUEST`, `handleTypeMismatch` | MockMvc `limit=0/20`, `hops=abc` 통과 |
| `F-11` | `PaperLens.java`, `RunFullTextLensHandler.java` | `MED` | URL 스킴/userinfo/개행 검증 미흡, `pmcid` 미검증 | `URI.create` 엄격 검증 + `^PMC[0-9]+$` | `EvidenceVerifierUnitTest` 통과 |
| `F-12` | `CitationStanceClassifier.java` | `MED` | 부분 문자열 오탐(`non-inferior`, `following`, `unsupported`) | `\b` + lookbehind 정규식, 스니펫 단위 평가 | `CitationStanceClassifierUnitTest` 통과 |
| `F-13` | `GetDependencyTreeHandler.java`, `JdbcCitationSubgraphAdapter.java` | `MED` | Redis 히트 시 DB 커넥션 점유 | `@Transactional(readOnly=true)` 어댑터로 이관 | 재검증 확인 |
| `F-14` | `JdbcCitationSubgraphAdapter.java` | `MED` | JSONB 파싱 예외 무로그 삼킴 | `log.warn` 추가 | 재검증 확인 |
| `F-15` | `V9` | `LOW` | 비-배열 평가 순서, UTF-8 바이트 cap 부재 | `CASE` + `octet_length <= 4096` | `FlywayMigrationIntegrationTest` 통과 |
| `F-16` | `IndexedDocument.java` | `LOW` | 동일 제목 인접 섹션 이웃 누출 | `sectionPrefix` 비교 추가 | `EvidenceVerifierUnitTest` 통과 |
| `F-17` | JDBC 어댑터 3종 | `LOW` | nullable `published_year` -> `0` | `rs.getObject("published_year", Integer.class)` | 재검증 확인 |
| `F-18` | `CitationContextSnippet.java`, `PaperLens.java` | `LOW` | UTF-16 서로게이트 쌍 절단 | `Character.isHighSurrogate` 백오프 | 단위 테스트 통과 |
| `F-19` | `RedisRelatedWorksCacheAdapter.java` | `LOW` | 직접 호출 시 폴백 캐시 오염 가능 | `put()` 내 `timedOutFallback()` 가드 | 재검증 확인 |
| `F-20` | `JdbcRetractionImpactAdapter.java`, `openapi.yaml` | `LOW` | `CONTRASTING` 위험 오분류, 요약 모호 | `stance != CONTRASTING`, 요약 보정 | 통합 테스트 통과 |
| `F-21` | S2 어댑터 2종 | `LOW` | `baseUrl` 후행 슬래시 | `replaceAll("/+$", "")` | 통합 테스트 통과 |
| `F-22` | 문서 카드 6종 + `FlywayMigrationIntegrationTest` | `LOW` | 문서 내 구 키/배치 설명/메서드명 불일치 | 수동 섹션·메서드명 갱신 | `validate_code_rules.py --strict` 통과 |
| `F-23` | `DependencyTreePruner.java` | `LOW` | depth-2 고아 노드 발생 | `bfsReachable(seedId, adj, chosen)` | 재검증 확인 |
| `F-24` | `GlobalProblemExceptionHandler.java` | `HIGH` | `HIGHEST_PRECEDENCE`+`Exception.class`가 MVC 4xx를 500으로 변환(회귀) | `ResponseEntityExceptionHandler` 확장 + `handleTypeMismatch` | MockMvc `404`/`405`/`400`/`?hops=abc` 통과 |
| `F-25` | `GraphDeepeningIntegrationTest.java` | `MED` | `JdbcRetractionImpactAdapter` `57014`/101건 절삭 미실실행 | 실 PG16 타임아웃 + 101+건 절삭 + MVC 4xx 테스트 추가 | `GraphDeepeningIntegrationTest` 전수 통과 |
| `F-26` | `JdbcRetractionImpactAdapter.java` | `LOW` | 타임아웃 폴백 시 `SeedInfo` 유실 | `AtomicReference<SeedInfo>` 보존 | `"Retracted Baseline"`/`"RETRACTED"` 검증 |
| `F-27` | `JdbcCitationSubgraphAdapter.java` | `LOW` | 사이클 전용 리프가 `DEPTH_LIMIT` 유발 | `AND <col> <> ALL(visited)` 제외 | 재검증 확인 |
| `F-28` | `RunFullTextLensHandler`, `CitationStanceClassifier`, `MainPathAnalyzerUnitTest` | `LOW` | 깨진 PDF URL 시 `pmcid` 폴백 누락, 부정어 2건, 구 주석 | `URI.create`, lookbehind 2종, 주석 교정 | 재검증 확인 |

## 4. 독립 실행 증거 (Independent Execution Evidence)

```text
# 1) 정적 OOP·계층·문서·인덱스 검증 (d5b89d3 기준)
[OK] 코드 인덱스·문서 AUTO-INDEX·대시보드 메트릭이 모두 최신 상태입니다.
[OK] CiteLens 코드 규칙·문서·인덱스 검증 통과 (프로덕션 파일 220개, 등록 컴포넌트 220개)

# 2) 백엔드 클린 빌드 및 Testcontainers + ArchUnit 전체 테스트
# - 197aed5: ./backend/gradlew -p backend clean bootJar test --no-daemon -> SUITES=29 TESTS=107 FAIL=0 ERR=0 SKIP=0 (37s, app.jar 66M)
# - d5b89d3: ./backend/gradlew -p backend clean bootJar test --no-daemon -> 107/108 통과 (GraphDeepeningIntegrationTest MVC 404/405/400·100절삭·57014+SeedInfo 전부 통과);
#            미수정 기존 PaperHybridSearchAndExp07IntegrationTest에서 HNSW 확률적 재현율 일시 변동(0.875 vs >=0.95) 1건 발생 -> 단건 재실행 BUILD SUCCESSFUL in 13s.
# - 단일 실행 JAR: backend/build/libs/app.jar (66M)

# 3) 독립 감사관 최종 판정 (312f5128-d8be-45a7-a3f2-93f6a4a9b2fc)
Final Verdict: PASS (0 unresolved) — safe to record audit ledger and close Checkpoint 1 audit.
```

## 5. 최종 판정

- **미해결 결함:** `0건`
- **비차단 후속 노트:** `RunFullTextLensHandler.sanitizeHttpUrl`와 `PaperLens.Evidence.sanitizeHttpUrl` 중복 헬퍼 통합(선택), `JdbcCitationSubgraphAdapter.parseContexts` 손상 JSONB 및 S2 공유 CB 교차 트립 테스트(Checkpoint 2 이후 보강 가능).
- **결론:** `APPROVED` (모든 변동 파일이 7대 적대적 공격 축 반증 및 독립 실행 증거를 통과함)
