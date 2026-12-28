# Stage 4 (`v2.3`) Checkpoint 1 적대적 차분 감사 리포트 (`Assume-Broken`)

- **감사 일시:** `2026-12-28`
- **기준 커밋 → 대상 커밋:** `5abfcb3f7e3f63798e2c6086f297c57e27dc1d56` → `86abaf0` (1차 `6147cfb` → 2차 `577e539` → 3차 `86abaf0`)
- **독립 감사 에이전트:** `Adversarial Diff Auditor Stage4 CP1` (`821daca4-7798-4adf-bb9c-0aa94dc56d1d`, 읽기 전용)
- **감사 결과 요약:** 발견 **`23건`** (`CRITICAL 2`, `HIGH 9`, `MEDIUM 9`, `LOW 3`) / 조치·재검증 완료 **`23건`** / **미해결 `0건` (`PASS`)**

## 1. 감사 범위

- `5abfcb3..86abaf0` 구간의 백엔드·SQL·프롬프트·OpenAPI·테스트 전수 **`66개`** 파일(샘플링 없음, 신규 보조 컴포넌트 5종 및 분산 가드 회귀 테스트 포함):
  - **SQL 마이그레이션 / 프롬프트 / 계약 (4):** `V10__add_diff_lens_and_author_trajectory.sql`, `diff-lens-v1.0.json`, `author-trajectory-v1.0.json`, `docs/api/openapi.yaml` (`0.9.0-v2.3`)
  - **shared (2):** `ErrorCode.java`, `SsrfUrlPolicy.java`
  - **paper (7):** `PaperAuthorDraft.java`, `NormalizedPaperDraft.java`, `Doi.java`, `ArxivId.java`, `PaperVectorSearchPort.java`, `JdbcPaperVectorSearchAdapter.java`, `EmbedSinglePaperUseCase.java`, `EmbedSinglePaperHandler.java` *(총 8개 중 `Doi`/`ArxivId` 수정 포함)*
  - **lens (29):** `DiffLensComparison.java`, `AuthorTrajectory.java`, `AuthorTrajectoryVerifier.java`, `ComparePaperLensesUseCase.java`, `GetPaperAuthorsUseCase.java`, `GetAuthorTrajectoryUseCase.java`, `GenerateAuthorTrajectoryUseCase.java`, `DiffLensRepositoryPort.java`, `DiffSynthesisLlmPort.java`, `AuthorTrajectoryRepositoryPort.java`, `AuthorTrajectoryLlmPort.java`, `LensSingleFlightLockPort.java`, `GeminiMonthlyBudgetGuardPort.java`, `RedisLensSingleFlightLockAdapter.java`, `RedisGeminiBudgetGuardAdapter.java`, `JdbcDiffLensAdapter.java`, `GeminiDiffSynthesisAdapter.java`, `JdbcAuthorTrajectoryAdapter.java`, `GeminiAuthorTrajectoryAdapter.java`, `ComparePaperLensesHandler.java`, `GetPaperAuthorsHandler.java`, `GetAuthorTrajectoryHandler.java`, `GenerateAuthorTrajectoryHandler.java`, `RunFullTextLensHandler.java`, `PaperLens.java`, `DiffLensResponseDto.java`, `DiffLensController.java`, `AuthorTrajectoryResponseDto.java`, `AuthorTrajectoryController.java`
  - **ingestion (20):** `PaperImportIdentifier.java`, `ImportedPaperSummary.java`, `AcademicBatchSourcePort.java`, `ArxivFallbackSourcePort.java`, `PaperImportLookupPort.java`, `OpenAlexAuthorExtractor.java`, `OpenAlexAbstractReconstructor.java`, `OpenAlexWorkMapper.java`, `OpenAlexBatchAdapter.java`, `ArxivMetadataAdapter.java`, `ArxivAtomDraftParser.java`, `SsrfSafeHttpClient.java`, `PaperAuthorBatchUpsertHelper.java`, `JdbcBulkPaperUpsertAdapter.java`, `JdbcPaperImportLookupAdapter.java`, `ImportPaperByIdentifierHandler.java`, `ImportPaperByIdentifierUseCase.java`, `IngestionConfig.java`, `PaperImportResponseDto.java`, `PaperImportController.java`
  - **테스트 (7):** `FlywayMigrationIntegrationTest.java`, `SsrfUrlPolicyUnitTest.java`, `DiffLensIntegrationTest.java`, `AuthorTrajectoryIntegrationTest.java`, `PaperImportAndSsrfIntegrationTest.java`, `LensDistributedGuardsIntegrationTest.java`, `IngestionAndExp06IntegrationTest.java`
  - **문서·스펙:** `docs/specs/V2_1_TO_V3_0_ENGINEERING_MARGINS.md` (`M-04` 동기 `200 OK` 정렬), 신규/수정 코드 문서 카드 및 `INDEX.json`/`INDEX.md`/`DEPENDENCY_GRAPH.md`

## 2. 전면 불신 공격 매트릭스

| 공격 축 | 주요 공격 시나리오 | 대상 파일/모듈 | 판정 |
| --- | --- | --- | --- |
| **축 1. DB · 트랜잭션 · SQL** | 한글 3바이트 UTF-8 JSONB `32KB` 초과 `23514`, 음수 토큰, `NULL`/미존재 저자 FK, 전체 `paper_lenses` `DISTINCT` 스캔, `created_at` 동률 비결정성, `merged_into_id` 고아 500, 대소문자 불일치 DOI, 배치 락 역순 데드락(`40P01`), 구 `paper_authors` 잔존 | `V10`, `JdbcDiffLensAdapter`, `JdbcAuthorTrajectoryAdapter`, `JdbcBulkPaperUpsertAdapter`, `PaperAuthorBatchUpsertHelper`, `JdbcPaperImportLookupAdapter` | `F-01`, `F-09`, `F-12`, `F-14`, `F-15`, `F-23` 조치 후 **PASS** |
| **축 2. 분산 상태 · 동시성 · 크래시** | 동일 DOI 동시 Import 중복 행 및 오판 `201`, Diff Lens/Trajectory 캐시 스탬피드(`Optional.empty()` 통과), `comparisonHash`/`sourceFingerprint` 버전 누락, Redis 락 오삭제 | `ImportPaperByIdentifierHandler`, `JdbcBulkPaperUpsertAdapter`, `ComparePaperLensesHandler`, `GenerateAuthorTrajectoryHandler`, `RedisLensSingleFlightLockAdapter`, `RedisGeminiBudgetGuardAdapter` | `F-03`, `F-08`, `F-13`, `F-21` 조치 후 **PASS** |
| **축 3. 장애 · 타임아웃 · 폴백 실실행** | `SsrfSafeHttpClient` 미연결 죽은 코드, `Content-Length` 초과 취소 예외 오매핑, `ofInputStream()` 느린 스트림 무타임아웃, arXiv 오류 `<entry>`, `422` 시 Outbox 부작용 선행 발행, CB OPEN 중 예산 소진/502 마스킹, `null` 항목 `break` 조기 종료 | `SsrfSafeHttpClient`, `OpenAlexBatchAdapter`, `ArxivMetadataAdapter`, `ArxivAtomDraftParser`, `ComparePaperLensesHandler`, `GeminiDiffSynthesisAdapter`, `GeminiAuthorTrajectoryAdapter`, `DiffLensComparison`, `AuthorTrajectoryVerifier` | `F-02`, `F-06`, `F-07`, `F-08`, `F-10`, `F-11`, `F-17`, `F-22`, `F-23` 조치 후 **PASS** |
| **축 4. API · 스키마 · 타입 계약** | `paperId=0` 시 `INVALID_FILTER_AST`, 깨진 JSON 본문 `errorCode`/`traceId` 누락, `EXCLUDED_NOISE` 404 오반환, `openapi.yaml` `400`/`503`/enum/동기 `200` 드리프트 | `GlobalProblemExceptionHandler`, `AuthorTrajectoryController`, `OpenAlexWorkMapper`, `docs/api/openapi.yaml`, `V2_1_TO_V3_0_ENGINEERING_MARGINS.md` | `F-16` 조치 후 **PASS** |
| **축 5. 아키텍처 · ADR · 문서 일치** | `application -> adapter` 참조, `OpenAlexWorkMapper` 상한 임박, `domain/` 순수성, `1 UseCase = 1 Handler`, `M-04`/`M-08` 분리 | `ArxivFallbackSourcePort`, `OpenAlexAbstractReconstructor`, `EmbedSinglePaperUseCase`, 전체 `lens`/`ingestion`/`paper`/`shared` | `F-02`, `F-19` 조치 후 **PASS** (`275/275`) |
| **축 6. 테스트 자체 감사** | `EXCLUDED_NOISE`, 동시 중복 Import, 동시 Diff 단일 실행, `V10` 음수/FK/64K/96K/공백, `F-20` 기본 포트, Redis 락/예산 실검증, Redis 예산 키 초기화 누락 | `FlywayMigrationIntegrationTest`, `SsrfUrlPolicyUnitTest`, `DiffLensIntegrationTest`, `AuthorTrajectoryIntegrationTest`, `PaperImportAndSsrfIntegrationTest`, `LensDistributedGuardsIntegrationTest` | `F-18` 조치 후 **PASS** |
| **축 7. 보안 · 시크릿 · 리소스 · Git 위생** | OpenAlex `|`·`,` 필터 인젝션 및 `%7C` 우회, IPv6 NAT64/6to4/Teredo/IPv4-compat/translated 우회, `Set.of` 기본 포트 크래시, `XXE`/5MB/1MB 상한, 시크릿/H2 유출 | `SsrfUrlPolicy`, `SsrfSafeHttpClient`, `PaperImportIdentifier`, `Doi`, `ArxivId`, `ArxivAtomDraftParser` | `F-04`, `F-05`, `F-06`, `F-07`, `F-20` 조치 후 **PASS** |

## 3. 발견 결함 및 수정 재검증

| ID | 심각도 | 결함 요약 | 조치 내용 | 재검증 커밋 / 결과 |
| --- | --- | --- | --- | --- |
| `F-01` | CRITICAL | 한글 UTF-8 JSONB `32KB` 초과 시 V10 `23514` → 500 | `V10` 상한 `64KB`/`96KB` 상향, 프롬프트/도메인 UTF-8 바이트 예산(`48KB`/`72KB`) 및 `evidenceRefs` 중복 제거·4건 상한 | `577e539` / **RESOLVED** |
| `F-02` | CRITICAL | `SsrfSafeHttpClient` 프로덕션 미연결(죽은 코드) | `OpenAlexBatchAdapter`, `ArxivMetadataAdapter`에 `fetchConfiguredEndpointBytes` 연결 (`Redirect.NEVER`, 5 MiB, `3s/8s`, polite UA) | `577e539` / **RESOLVED** |
| `F-03` | HIGH | 동시 중복 Import 시 중복 `papers` 행 및 오판 `201` | `JdbcBulkPaperUpsertAdapter` 단건 `pg_advisory_xact_lock(hashtext(...))` + `UpsertResult.insertedCount` + 2스레드 회귀 테스트 | `577e539` / **RESOLVED** |
| `F-04` | HIGH | DOI `|`·`,` 및 `%7C` 필터 인젝션 | `PaperImportIdentifier`·`Doi`·`OpenAlexBatchAdapter` 구분자/인코딩 차단, query/fragment 거부, 반환 ID 일치 검증 | `577e539` / **RESOLVED** |
| `F-05` | HIGH | IPv6 전환 대역(NAT64/6to4/Teredo 등) 우회 및 포트 미제한 | `isBlockedIpv6` 전 대역 차단 + 명시적 `Set<Integer> allowedPorts` 적용 | `577e539` / **RESOLVED** |
| `F-06` | HIGH | `ofInputStream()` 느린 스트림 무타임아웃 및 DNS TOCTOU | `BoundedByteSubscriber` + `AtomicBoolean tooLarge` + `Content-Length` 사전 거부. *(잔여 수용: JDK 21 `HttpClient` 소켓 DNS 피닝 미지원 트레이드오프 명시)* | `577e539` / **RESOLVED** |
| `F-07` | HIGH | arXiv 오류 `<entry>` 오적재 및 크기/XML 보안 미흡 | `/api/errors`·비-`/abs/`·ID 불일치 거부, `5 MiB` 상한, `FEATURE_SECURE_PROCESSING`, `XIncludeAware(false)`, 분야 추론 | `577e539` / **RESOLVED** |
| `F-08` | HIGH | `422` 선행 Outbox 부작용 및 동시 종합 스탬피드 | `lensesByPaper.size() < 2` 사전 검증, 승자 재조회 + `LockResult` 대기/폴링(`F-21`로 완전 해소) | `86abaf0` / **RESOLVED** |
| `F-09` | HIGH | `merged_into_id` 500, 대소문자 DOI·구 arXiv 불일치 | `COALESCE(p.merged_into_id, p.id)`, DOI `lower()`, `ArxivId.normalizeLegacyCase` 적용 | `577e539` / **RESOLVED** |
| `F-10` | HIGH | 음수 토큰, 비허용 `axis`, 무관 논문 근거, 연대 역순 | `Math.max(0, ...)`, `VALID_AXES`, 양끝점 `(from/to)` 근거 제한, `fromYear <= toYear`, dedup/4건 상한 | `577e539` / **RESOLVED** |
| `F-11` | HIGH | LLM 월간 예산 미보호, 16K자 무경계 절삭, 응답 무상한 | `RedisGeminiBudgetGuardAdapter`(Lua 원자 캡) 연결, `10K자` 논문 단위 조립, `1 MiB` 응답 상한 | `577e539` / **RESOLVED** |
| `F-12` | MEDIUM | `DISTINCT paper_lenses` 풀스캔 및 비결정 정렬 | `EXISTS` 전환, `id DESC` tie-breaker 추가, `p_root` `merged_into_id IS NULL` 조인 | `577e539` / **RESOLVED** |
| `F-13` | MEDIUM | 해시/지문 `schemaVersion`·`promptVersion` 누락 및 경합 | 양 해시에 버전 정보 포함 + `LockResult` Single-Flight 직렬화(`F-21`로 완전 해소) | `86abaf0` / **RESOLVED** |
| `F-14` | MEDIUM | 배치 락 역순, `orcid` 손실, 구 저자 링크, 예외 전파 | `TreeMap`/키 정렬, `orcid` 병합, 구 링크 `DELETE`, `OpenAlexWorkMapper` `try/catch` | `577e539` / **RESOLVED** |
| `F-15` | MEDIUM | `V10` 저자 FK·정규식·공백·`NULL` 배열 제약 미흡 | FK `ON DELETE CASCADE`, `^A[0-9]{1,32}$`, `btrim <> ''`, `array_position IS NULL` 추가 | `577e539` / **RESOLVED** |
| `F-16` | MEDIUM | `paperId=0` 코드, JSON 파싱 오류 `errorCode`, OpenAPI 드리프트 | `handleHttpMessageNotReadable` 오버라이드, `INVALID_REQUEST`, `EXCLUDED_NOISE` `422`, `openapi.yaml`/`M-04` 동기화 | `577e539` / **RESOLVED** |
| `F-17` | MEDIUM | 서로게이트 절단, `valueOf` 비가드, CB OPEN 마스킹 | 서로게이트 안전 절단, `LensAxisType.valueOf` 가드/로그, `CallNotPermittedException` 명시 처리 | `577e539` / **RESOLVED** |
| `F-18` | MEDIUM | `EXCLUDED_NOISE`·동시성·V10 음성·Redis 키 정리 누락 | 전 테스트 스위트 확장 및 `LensDistributedGuardsIntegrationTest` 신설 | `577e539` / **RESOLVED** |
| `F-19` | LOW | `OpenAlexWorkMapper` 244줄, 이중 prefix 제거, UA 하드코딩 | `OpenAlexAbstractReconstructor` 분리(230L), `stripPrefixOnce`, polite UA, 날짜 생성 안전화 | `577e539` / **RESOLVED** |
| `F-20` | MEDIUM | `Set.of(80, 443, ...)` 기본 포트 중복 예외 | `!allowHttp` / `-1,80,443` 분기 처리 + `http://doi.org/...` 회귀 테스트 | `86abaf0` / **RESOLVED** |
| `F-21` | MEDIUM | `tryAcquire` `Optional.empty()` 시 동시 LLM 호출 통과 | `sealed interface LockResult { Acquired, Busy, Unavailable }`, `Busy` 2s 폴링 후 `409`, 2스레드 WireMock 1회 검증 | `86abaf0` / **RESOLVED** |
| `F-22` | LOW | `CircuitBreaker` OPEN 중 예산 사전 차감 | `reserveMicroUsd`를 CB 내부로 이동 + `EXTERNAL_BUDGET_EXCEEDED` CB 예외 제외 | `86abaf0` / **RESOLVED** |
| `F-23` | LOW | `HashMap` 삭제 순서 및 `null` 항목 `break` 조기 종료 | `TreeMap` 정렬 삭제 + `null` 항목 `continue` 분리 | `86abaf0` / **RESOLVED** |

## 4. 독립 실행 증거

- **정적 거버넌스 / 양방향 인덱스 (`86abaf0`):**
  - `python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict` → **`[OK] CiteLens 코드 규칙·문서·인덱스 검증 통과 (프로덕션 파일 275개, 등록 컴포넌트 275개)`**
- **클린 빌드 + 단일 JAR + 전체 백엔드 테스트 (`86abaf0`):**
  - `./backend/gradlew -p backend clean bootJar test --no-daemon` → **`BUILD SUCCESSFUL in 41s`**
  - JUnit XML 집계 → **`SUITES=34 TESTS=173 FAIL=0 ERR=0 SKIP=0`**
  - 단일 패키징 산출물 → `backend/build/libs/app.jar` (`66M`, `-plain.jar` 미존재)
- **수용된 문서화 트레이드오프 및 후속 비차단 노트:**
  - JDK 21 `HttpClient`는 소켓 계층 커스텀 DNS 피닝 훅을 제공하지 않으므로 `ALLOWED_EXTERNAL_HOSTS` 7개 고정 HTTPS 호스트 + TLS 인증서 검증 + `Redirect.NEVER` + 홉별 재검증으로 방어하고 해당 제약(`F-06`)을 명시한다.
  - CP2 문서 동기화 시 `docs/api/openapi.yaml`의 `/lenses/compare`, `/authors/{authorId}/trajectory/jobs`에 `409 Conflict` 응답 스키마를 병기한다.

## 5. 최종 판정

- **판정:** **`PASS` (미해결 결함 0건, 23/23 조치 및 독립 재검증 완료)**
- **다음 조치:** `AUDIT_LEDGER.json` 갱신 및 CP1 원격 푸시 후 `Stage 4 (v2.3)` Checkpoint 2(프론트엔드 UI + `Stage 3` 비차단 정리 + `README.md` + Zero-Trust Gate #3)로 진행한다.
