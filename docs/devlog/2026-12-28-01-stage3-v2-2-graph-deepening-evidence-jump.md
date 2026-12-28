# [2026-12-28-01] Stage 3 (`v2.2`) 그래프 심화 · 인용 문맥/입장 · SPC 주경로 · Evidence Jump 구현 및 2단계 적대적 감사

- **작성일:** 2026-12-28
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 버전 / 마일스톤:** `CiteLens v2.2` (`Stage 3`)
- **관련 요구사항:** `FR-303`, `FR-304`, `NFR-07`, `M-03`, `M-08`
- **관련 감사 리포트:**
  - [`2026-12-28-01-stage3-checkpoint1-backend.md`](../audits/2026-12-28-01-stage3-checkpoint1-backend.md) (`28/28` 수정·통과)
  - [`2026-12-28-02-stage3-v2-2-zero-trust-gate2.md`](../audits/2026-12-28-02-stage3-v2-2-zero-trust-gate2.md) (`8/8` 수정·통과)

---

## 1. 작업 목표
- `Stage 3 (v2.2)`의 핵심 백엔드·프론트엔드 기능을 `250줄`(Java) / `220줄`(TS/TSX) 상한과 헥사고날 경계 안에서 구현하고, Checkpoint 1(백엔드)과 Checkpoint 2(프론트엔드·`README.md`) 각각에 대해 독립 읽기 전용 적대적 감사를 통과시킨다.
- 세부 범위: `V9` 인용 문맥·입장 저장(`M-03`), Semantic Scholar `/references`·`/citations` 보강, `MainPathAnalyzer` SPC 연속 주경로, Co-citation/Bibliographic Coupling 연관 논문(`400ms` 타임아웃 가드), 철회 폭발 반경 1~3홉(`LIMIT 101` `truncated`), `Evidence Jump` 전후 문맥·OA 안전 링크, `App.tsx` 사전 분리 및 Semantic Scholar 필수 출처 고지(`utm_source=api`).

## 2. 가설 기반 엔지니어링 로그 및 주요 수정 사유

1. **[Checkpoint 1 백엔드 감사 — `F-01`~`F-28` 28건 발견 및 전량 해결]**
   - **가설:** 초기 테스트 `103/103` 통과에도 JSON 이스케이프 길이, DAG 절삭 연속성, 재보강 멱등성, Resilience4j 공유 상태, 예외 우선순위에 결함이 숨어 있을 수 있다.
   - **주요 발견 및 수정:**
     - `F-01`: `CitationContextSnippet`이 원문 문자 수만 제한해 `\"`/`\\`/제어문자(`\u0000`)가 `V9` `<=1200` 체크 제약을 초과하며 배치 전체 롤백을 일으킬 수 있음 → 제어문자 제거, 서로게이트 안전 절삭, 직렬화 `<=1,180자` 강제 및 `V9` `CASE`+`octet_length <= 4096` 보강.
     - `F-02`: `MainPathAnalyzer.capPathLength`가 중간 노드를 건너뛰어 비연속 경로(`[1,2,4,5,7]`)를 반환 → 시드를 포함하는 연속 최고-SPC 슬라이딩 윈도우(`1~5편`), 부분 사이클 검출(`topo.size() < nodeSet.size()`), 고립 시드 폴백, 250노드 cap 시 시드 보존 적용.
     - `F-03`/`F-04`: `JdbcCitationEdgeContextAdapter`의 무조건 덮어쓰기 및 N+1 `lower(external_id)` 조회 → 비파괴 `CASE WHEN` 갱신, 단일 `ANY(?)` 배치 조회, `idx_paper_external_ids_doi_lower` 부분 인덱스 추가.
     - `F-05`: Rate Limit 대기가 CB 내부에서 실행돼 로컬 대기가 원격 장애로 집계됨 → `IngestionConfig`에 공유 `semanticScholarCircuitBreaker`/`Bulkhead` 빈 등록, Rate Limit 외부 분리, `FetchOutcome.partialFailure` 전파.
     - `F-24`(2차 재감사 회귀 검출): `GlobalProblemExceptionHandler`에 추가한 `@Order(HIGHEST_PRECEDENCE)`와 `handleUnexpected(Exception.class)`가 Spring MVC 4xx(`404`/`405`/`400`)를 `500`으로 가로챔 → `ResponseEntityExceptionHandler` 확장 + `handleTypeMismatch` 오버라이드로 교정하고 MockMvc 회귀 테스트(`404`/`405`/`400`/`?hops=abc`) 추가.
     - `F-08`/`F-09`/`F-25`/`F-26`: `JdbcRelatedWorksAdapter` 단일 400ms 벽시계 예산 적용, `JdbcRetractionImpactAdapter` `REQUIRES_NEW`+`1000ms`+`LIMIT 101` `truncated`+`AtomicReference<SeedInfo>` 적용 및 실 PG16 `LOCK TABLE`/101건 절삭 회귀 테스트 추가.
     - `F-11`/`F-12`/`F-28`: `PaperLens.Evidence`·`RunFullTextLensHandler` `URI.create` 엄격 검증 및 `^PMC[0-9]+$` 검사, `CitationStanceClassifier` 단어 경계 `\b`·부정 회피 정규식 전환.
   - **결과:** 커밋 `d5b89d3`에서 독립 감사관 `PASS (0 unresolved)` 확정 및 `AUDIT_LEDGER.json` 기록(`54de6ac`).

2. **[Checkpoint 2 프론트엔드·Gate #2 감사 — `F-01`~`F-08` 8건 발견 및 전량 해결]**
   - **가설:** 신규 React 훅과 드로어에 Abort 레이스, 스테일 UI, OpenAPI 필수 필드 드리프트, 접근성 대비 결함이 존재할 수 있다.
   - **주요 발견 및 수정:**
     - `F-01`: `useDependencyTree`에 `setData(null)` 추가 + 3개 데이터 훅 `.then()` 최상단 `controller.signal.aborted` 가드 추가.
     - `F-02`: `App.test.tsx` `localStorage?.clear?.()` 및 `?paperId=4` 검증 추가, `useUrlDeepLink.test.ts`·`useDependencyTreeHooks.test.ts` 신설, 컴포넌트 테스트 6종(RFC 7807 `500`/빈 상태/경계/포커스/드로어 자동 종료) 보강.
     - `F-03`~`F-07`: `treeTypes.ts` 5개 필드 필수화(`openapi.yaml` 1:1 일치), `.cl-evidence-neighbor` `var(--cl-text-muted)`(`5.74:1`), 타임아웃 시 모순 빈 문구 제거, `EvidenceJumpDrawer` 선행 제어문자 차단 및 포커스 이동/복원, `useUrlDeepLink` `history.state` 보존, 미사용 `@citelens-depends-on` 제거.
   - **결과:** 커밋 `5abfcb3`에서 독립 감사관 `PASS (0 unresolved)` 확정.

## 3. 구현 및 변경 내역
- **Backend (`128a91d` → `197aed5` → `d5b89d3`):**
  - 마이그레이션: `V9__enrich_citation_contexts_stance_and_cocitation.sql` (`CL-TRE-SQL-002`)
  - 도메인/포트/핸들러/어댑터 신규 28종 (`dependencytree` SPC·RelatedWorks·RetractionImpact·Stance/Snippet, `ingestion` S2 CitationContext/EdgeContextAdapter/StanceClassifier)
  - 수정: `PaperLens.java`, `IndexedDocument.java`, `EvidenceVerifier.java`, `RunFullTextLensHandler.java`, `GlobalProblemExceptionHandler.java`, `JdbcCitationSubgraphAdapter.java`, `DependencyTreePruner.java`, `RedisDependencyTreeCacheAdapter.java`(`v3`), `IngestionConfig.java`, `SemanticScholarEnrichmentAdapter.java`, `docs/api/openapi.yaml`(`0.8.0-v2.2`)
  - 테스트: 신규 4종 + 수정 4종 (`Testcontainers` PG16 + Redis 7 + WireMock)
- **Frontend & Docs (`074bd37` → `5abfcb3`):**
  - `shared`: `AppHeader.tsx`, `AppFooter.tsx`(S2 `utm_source=api`), `useUrlDeepLink.ts`, `App.tsx` 분리
  - `dependencytree`: `treeTypes.ts`, `treeApi.ts`, `useDependencyTree.ts`, `useRelatedWorks.ts`, `useRetractionImpact.ts`, `TreeEdgeContextCard.tsx`, `RelatedWorksPanel.tsx`, `RetractionImpactPanel.tsx`, `DependencyTreePanel.tsx`
  - `lens`: `lensTypes.ts`, `EvidenceJumpDrawer.tsx`, `PaperLensPanel.tsx`
  - `README.md`(`v2.2`·S2 출처 고지), `citelens.css`, 신규 문서 카드 9종 + 갱신 25종, 신규 Vitest 7종(컴포넌트 5 + 훅 2) + 기존 3종 갱신

## 4. 검증 및 수치 (테스트 기록)
- **정적 규칙 및 양방향 인덱스:**
  - `validate_code_rules.py --strict`: **`229 / 229` 위반 0건** (`Java <= 250줄`, `TS/TSX <= 220줄`, `@citelens-*` 일치)
  - `index_codebase.py --check`: **드리프트 0건**
- **Backend (`./backend/gradlew -p backend clean bootJar test --no-daemon`):**
  - **`BUILD SUCCESSFUL in 39s`**, **`SUITES=29 TESTS=108 FAIL=0 ERR=0 SKIP=0`**, 단일 실행 JAR `backend/build/libs/app.jar` (`66M`)
  - 참고: `d5b89d3` 실행 중 미수정 기존 `PaperHybridSearchAndExp07IntegrationTest`에서 HNSW 확률적 재현율 1회 변동(`0.875` vs `>=0.95`) 관측 후 단건 재실행(`13s`) 및 최종 클린 빌드(`task-3909`, `39s`) 모두 `108/108` 전원 통과.
- **Frontend (`npm --prefix frontend run typecheck && lint && test && build`):**
  - `tsc --noEmit`: `0 errors`, `eslint src`: `0 errors / 0 warnings`
  - Vitest: **`15 files passed (15), 32 tests passed (32)`** (`1.97s`)
  - `vite build`: **`dist/assets/index-CUvy4Dv9.js 448.79 kB`** (`671ms`)
- **보안/H2 스캔:** Tracked 소스 실제 시크릿·H2 혼입 **`0건`**
- **적대적 감사 원장 (`AUDIT_LEDGER.json`):** CP1 `28/28` + Gate #2 `8/8` = **`36/36` 전량 해결, 미해결 `0건`**, `audit_tracker.py check --validate-ledger --strict-due` 종료 코드 `0`

## 5. 다음 작업 (Next Step)
- [ ] **`Stage 4 (v2.3)`** 착수 — 로컬 `citelens` DB `V9` 마이그레이션 적용 후 라이브 S2 인용 문맥·입장 보강 스모크 테스트 + 후속 기능(예: `PaperLensPanel` `onClose` `useCallback` 메모이제이션, `useDependencyTreeHooks.test.ts` 매크로태스크 flush, `RetractionImpactPanel.test.tsx` `criticalDependency` 양면 표본, `RunFullTextLensHandler`·`PaperLens` URL 헬퍼 공유화) 검토
- [ ] `Stage 5 (v2.4)` Promptfoo Golden-20 회귀·Batch API·3계층 시맨틱 캐시(`EXP-09`)
