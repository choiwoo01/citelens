# [2026-12-28-02] Stage 4 (`v2.3`) Diff Lens · 저자 관점 진화 궤적 · 실시간 DOI/arXiv 유입 & Zero-Trust Gate #3 완료

- **작성일:** 2026-12-28
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 버전 / 마일스톤:** `Stage 4 (v2.3)` — Checkpoint 1 (`86abaf0` / `154dc7d`) & Checkpoint 2 (`85ee7dd` / `c7e833c`)
- **관련 요구사항:** `FR-103`, `FR-403`, `FR-404`, `NFR-03`, `NFR-06`, `NFR-07`, `NFR-09`
- **관련 감사 리포트:** [CP1 백엔드 감사 (23/23)](../audits/2026-12-28-03-stage4-checkpoint1-backend.md) · [CP2 / Gate #3 전수 감사 (8/8)](../audits/2026-12-28-04-stage4-v2-3-zero-trust-gate3.md)

---

## 1. 작업 목표
- `Stage 4 (v2.3)`의 핵심 3대 기능 — **`FR-403` 다중 논문 5축 비교 매트릭스(`Diff Lens`)**, **`FR-404` 저자 관점 진화 궤적(`AUTHOR_TRAJECTORY`)**, **`FR-103` 실시간 DOI/arXiv/OpenAlex 단건 유입(OWASP API7 SSRF 방어)** — 을 백엔드(`V10`)부터 프론트엔드 UI·OpenAPI 계약·테스트·문서·Zero-Trust 감사까지 완결한다.

## 2. 채팅 Q&A 및 가설 기반 엔지니어링 로그

1. **[JDK 21 `HttpClient` 유지 vs Apache HttpClient 5 도입 (`F-06`)]**
   - **가설 (Hypothesis):** 단건 유입 SSRF 방어에서 외부 라이브러리 없이 JDK 21 `HttpClient` + `SsrfUrlPolicy` + `BoundedByteSubscriber`만으로 충분한지 검증.
   - **검토 대안:** Apache HttpClient 5(소켓 레벨 DNS 고정 지원) 추가 vs JDK 21 `HttpClient` 유지.
   - **관측 및 판단 근거:** 운영 아웃바운드 호출은 7개 하드코딩 HTTPS 호스트·TLS 인증서 검증·`Redirect.NEVER`·홉당 재검증·`Content-Length` 선차단·`AtomicBoolean tooLarge`로 통제 가능해 의존성 증가를 회피하고, 잔여 소켓 레벨 DNS pinning 한계를 감사 리포트에 명시했다.
   - **최종 결정:** JDK 21 `HttpClient` + `SsrfSafeHttpClient` 유지.

2. **[`POST /api/v1/authors/{authorId}/trajectory/jobs` 응답 계약 (`200` vs `202`)]**
   - **가설:** 저자 궤적 생성은 사전 분석된 2~6편 요약만 합성하므로 동기 `200 OK` + single-flight 락(`409 Conflict`)이 사용자 경험과 단순성에 유리.
   - **최종 결정:** `docs/api/openapi.yaml`과 `V2_1_TO_V3_0_ENGINEERING_MARGINS.md`를 동기 `200 OK` + `409 Conflict`로 정렬했다.

3. **[확장된 `409 Conflict` 테스트가 잡아낸 재시도 UX 결함 (`F-08`)]**
   - **가설:** Gate #3 감사(`F-03`)로 `409`/`503` 오류 테스트가 추가되면 UI 상태 전이 취약점이 드러날 것.
   - **관측 지표 / 실패 원인:** `AuthorTrajectoryPanel.tsx`에서 `t.selectedAuthorId && !t.loadingTrajectory && !t.trajectory && t.notYetGenerated && !t.errorMessage` 조건 때문에 `409` 일시 충돌 후 `궤적 생성` 버튼이 사라져 사용자가 재시도할 수 없었다.
   - **수정 결과:** `&& !t.errorMessage` 조건을 제거하고 `409 → 422 → 503` 연속 재시도 테스트 통과를 확인했다.

4. **[Diff Lens 큐잉 피드백 및 `DocumentType` 목 드리프트 (`F-01`, `F-02`)]**
   - **관측 지표:** `enqueuedJobs: []`이고 `skippedEnqueuePaperIds: [9]`만 반환될 때 상태 배너가 침묵하던 결함(`F-01`)과, `PaperImportBar.test.tsx`가 비유효 `'JOURNAL_ARTICLE'`을 쓰던 문제(`F-02`)가 독립 감사에서 포착되었다.
   - **수정 결과:** `lastAction`·`newlyQueuedCount`·`alreadyCompletedCount`·제외 ID 배너를 분리하고, 3개 신규 테스트 모두 `satisfies` 타입 검증을 적용했다.

5. **[IDE Gradle Java 25 충돌 및 `WORK_DASHBOARD.md` 정합성 실사 질의]**
   - **IDE Gradle Java 25 (`Unsupported class file major version 69`):** 미해결. `vscjava.vscode-gradle`/`redhat.java` 확장이 내장 Java 25를 선택하나 Gradle `8.11.1`은 Java 23(`67`)까지만 지원한다. `build.gradle.kts`에는 컴파일용 Java 21 Toolchain만 있고 `.vscode/settings.json`에 `java.import.gradle.java.home`이 빠져 있어 IDE 확장만 충돌한다(사용자 확인 후 `.vscode/settings.json`에 `/home/choiw/.sdkman/candidates/java/21-tem` 고정 예정).
   - **로컬 `citelens` DB `V9`·`V10`:** `Testcontainers`에서는 검증 완료(`34 suites / 173 tests`)되었으나 로컬 상시 `citelens` DB 라이브 스모크는 미실행 상태.
   - **`App.tsx` 줄 수:** `219/220`줄(현재 통과, 다음 수정 전 `useCompareBasket` 훅 분리 필요).
   - **문서 불일치 실사:** ① 테스트 파일 `53` = `backend` `.java` `35`(`34` 스위트 + 공통 `AbstractIntegrationTest.java` `1`) + Frontend `18`(정상 집계 차이), ② 예산 가드는 OpenAlex 일 \$0.95(`RedisDailyBudgetGuardAdapter`, `citelens:budget:{source}:{yyyyMMdd}`)와 Gemini 월 \$9.50(`RedisGeminiBudgetGuardAdapter`, `citelens:budget:gemini:{yyyyMM}`) 2개가 병행 구현(정상, `NFR-03` 행 표기 병기 권장), ③ `WORK_DASHBOARD.md` 섹션 7의 `EXP-01~06`은 구버전 문구(`EXP-01~12`로 수정 필요).

## 3. 구현 및 변경 내역

### Checkpoint 1 — Backend / `V10` / OpenAPI (커밋 `6147cfb` → `577e539` → `86abaf0` → `154dc7d`)
- **`shared` / `paper`:** `SsrfUrlPolicy` (`CL-SHR-DOM-004`), `ErrorCode` (`UNPROCESSABLE_ENTITY`, `SSRF_BLOCKED`, `AUTHOR_NOT_FOUND`), `PaperAuthorDraft`, `NormalizedPaperDraft` 확장, `Doi`/`ArxivId` 정규화, `EmbedSinglePaperUseCase`/`Handler`.
- **`V10` (`CL-LNS-SQL-002`):** `lens_comparisons`(64KB 상한, 2~5편), `author_trajectories`(96KB 상한, 2~6편, FK `ON DELETE CASCADE`, `id DESC` 인덱스).
- **`FR-403` / `FR-404` (`lens`):** `DiffLensComparison`, `AuthorTrajectory`, `AuthorTrajectoryVerifier`, `RedisLensSingleFlightLockAdapter`(UUID+Lua, `sealed interface LockResult`), `RedisGeminiBudgetGuardAdapter`(Lua 월간 하드캡), Gemini/JDBC 어댑터 및 컨트롤러.
- **`FR-103` (`ingestion`):** `PaperImportIdentifier`, `SsrfSafeHttpClient`(`Redirect.NEVER`, `BoundedByteSubscriber`), `ArxivAtomDraftParser`(XXE 방어), `PaperAuthorBatchUpsertHelper`(`TreeMap` 데드락 방지), `JdbcBulkPaperUpsertAdapter`(`pg_advisory_xact_lock`), `PaperImportController`(`201`/`200`).

### Checkpoint 2 — Frontend / 계약 / 테스트 / 문서 (커밋 `85ee7dd` → `c7e833c`)
- **신규 Frontend (10개):** `ingestion/{model/ingestionTypes, api/ingestionApi, hooks/usePaperImport, components/PaperImportBar}`, `lens/{model/diffAndTrajectoryTypes, api/diffTrajectoryApi, hooks/useDiffLens, hooks/useAuthorTrajectory, components/DiffLensPanel, components/AuthorTrajectoryPanel}`.
- **수정 Frontend·스타일·계약:** `App.tsx`(`219L`), `PaperSearchPanel.tsx`(`173L`, `+ 비교` 5편 상한·`aria-label`), `PaperLensPanel.tsx`(`185L`, `useCallback`), `AppHeader.tsx`(`v2.3`), `citelens.css`(중복 `.cl-alert-info` 제거), `docs/api/openapi.yaml`(`409 Conflict` 및 태그 설명 최신화).
- **문서·테스트:** 신규 코드 문서 카드 `10개`, 수정 `4개`, 자동 동기화 `21개`, 신규 Vitest 스위트 `3개`(`PaperImportBar`, `DiffLensPanel`, `AuthorTrajectoryPanel`), Stage 3 테스트 보강(`RetractionImpactPanel`, `useDependencyTreeHooks`), `App.test.tsx` `+ 비교` 연결 검증, `README.md`(`v2.3`).

## 4. 검증 및 수치 (테스트 기록)
- **실행 명령어:**
  ```bash
  ./backend/gradlew -p backend clean bootJar test --no-daemon   # CP1 (86abaf0)
  python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync
  python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict
  python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --check
  npm --prefix frontend run typecheck && npm --prefix frontend run lint && npm --prefix frontend test && npm --prefix frontend run build
  python3 .agents/skills/adversarial-audit/scripts/audit_tracker.py check --validate-ledger --strict-due
  ```
- **정량 검증 결과:**
  | 항목 | 결과 |
  | --- | --- |
  | Backend (`clean bootJar test`) | `BUILD SUCCESSFUL` — `SUITES=34`, `TESTS=173`, `FAIL=0`, `ERR=0`, `SKIP=0`, `app.jar 66M` |
  | 정적 OOP·인덱스 (`validate_code_rules.py --strict`) | 프로덕션 `285개` / 등록 컴포넌트 `285개` / 위반 `0건` |
  | Frontend (`typecheck` / `lint` / `vitest` / `build`) | `0 errors`, `0 warnings`, `18 files / 42 passed`, `dist/assets/index-Di7cwvxT.js 467.65 kB` |
  | 적대적 차분 감사 (CP1 / Gate #3) | CP1 **`23/23` 해결** + Gate #3 **`8/8` 해결 (`0` 미해결, `PASS`)** |
  | 시크릿 / H2 / `any` / `components/` 직접 `fetch` | `0건` |

- **에러 재현 및 해결 로그:**
  - `task-4548`: 확장된 `409 Conflict` 테스트에서 `AuthorTrajectoryPanel`의 재시도 버튼 소실 결함(`F-08`) 재현 → `!t.errorMessage` 조건 제거로 해결(`task-4554` `42/42` 통과).
  - 초기 `DiffLensPanel.test.tsx` / `RetractionImpactPanel.test.tsx` 단언 2건(`getAllByText`, 배지명 `'핵심 의존'`) 수정 후 전량 통과.

- **세션 종료 리소스 및 포트 정리 확인 (`1141f07` 기준):**
  - 실행 중인 백그라운드 태스크·Docker 컨테이너 `0개`, 데이터 볼륨 `citelens_pg_data` 보존 확인(333편 큐레이션 + 500K `citelens_scale` 유지).
  - 대기 중이던 Gradle 8.11.1 데몬 2개(`PID 1947`, `PID 2235`, 포트 `34923`·`46521`)를 `./backend/gradlew -p backend --stop`으로 종료(`2 Daemons stopped`).
  - `ss -ltnp` 재확인 결과 프로젝트 포트(`5173`, `8080`, `5432`, `6379`, `8070`, `9090`, `3000`, `16686`, `9222`) 및 데몬 포트 모두 해제되었고, 메모리(`free -h`)는 `5.3Gi used / 10Gi available` → `4.5Gi used / 11Gi available` (`Swap: 0B / 4.0Gi`)로 회수됨.
  - 감사 원장(`audit_tracker.py check --validate-ledger --strict-due`): `[OK]` (`c7e833c` 기준 `0/3` 커밋, `0/6` 파일, `0/250` 줄, `0/1` 고위험).

## 5. 다음 작업 (Next Step)

### Stage 5 사전 정리 (다음 작업 시작 시 일괄 선행)
- [ ] `.vscode/settings.json`에 `"java.import.gradle.java.home": "/home/choiw/.sdkman/candidates/java/21-tem"` 추가 (IDE Gradle Java 25 `major version 69` 충돌 해소)
- [ ] `WORK_DASHBOARD.md` 섹션 7(`EXP-01~06` → `EXP-01~12`) 및 섹션 3 `NFR-03`(OpenAlex 일 \$0.95 + Gemini 월 \$9.50 병기) 문구 정리
- [ ] `App.tsx`(`219/220`줄) 비교 바구니 상태를 `useCompareBasket` 훅으로 사전 분리
- [ ] 로컬 `citelens` DB(`citelens_pg_data`, 333편)에 `docker compose --profile app up -d`로 `V9`·`V10` 적용 및 `FR-103`/`FR-403`/`FR-404` 라이브 스모크 확인

### Stage 5 (`v2.4`) 본 작업
- [ ] `EXP-09` LLMOps 회귀(Promptfoo Golden-20), Gemini Batch API, 3계층 LLM 캐시 및 SSE(`SseEmitter`) 실시간 진행 스트리밍(`ADR-012`, `ADR-013`) 구현·검증
