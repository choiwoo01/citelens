# [2026-12-28-02] 적대적 차분 감사 리포트: `Stage 3 (v2.2) Checkpoint 2 & Zero-Trust Gate #2`

- **감사 일시:** 2026-12-28 22:57+09:00
- **기준 커밋 (`last_audited_commit`):** `d5b89d3f13d72d5f5cacc8b0e32270312386c779`
- **대상 커밋 (`HEAD`):** `5abfcb3f7e3f63798e2c6086f297c57e27dc1d56` (`54de6ac` → `074bd37` → `5abfcb3`)
- **발동 사유:** `prod_commits 2/3, prod_files 16 >= 6, prod_lines 1007 >= 250` + **`Stage 3 (v2.2)` 마일스톤 Gate #2 전환**
- **검토 원칙:** 전면 불신 (`Assume-Broken / Guilty-Until-Proven-Innocent`) — 모든 변동 파일 100% 대상
- **독립 감사관:** 읽기 전용 `research` 서브에이전트 `Adversarial Stage-Gate Auditor CP2` (`f31e1e56-6620-402e-a107-f1b84fe4cb14`, 2회차 반증 및 재검증 수행)

---

## 1. 감사 범위 (100% Diff Coverage)

| 구분 | 파일 수 | 비고 |
| --- | ---: | --- |
| High-Risk | `0` | 백엔드/스키마/계약 고위험 파일은 Checkpoint 1(`2026-12-28-01`) 감사 완료 |
| Production | `16` | TS/TSX 전 파일 `<= 203줄` (`220줄` 상한 엄수) |
| Tests | `10` | 기존 3종 갱신 + 신규 7종(컴포넌트 5종 + 훅 2종) |
| Docs / Config | `36` | `README.md`, `citelens.css`, 코드 문서 카드 34종(신규 9 + 갱신 25) |

- `audit_tracker.py scope` 대상 파일 누락: **0건**

## 2. 전면 불신 공격 매트릭스 (Assume-Broken Proof Matrix)

| 대상 파일 | 위험 등급 | 가정한 결함 (공격 시나리오 / 축) | 검증 방법 | 실실행 증거 | 판정 |
| --- | --- | --- | --- | --- | --- |
| `frontend/src/App.tsx` | `LOW` | 축4·5: 과대 컴포넌트·무한 루프·`fetch` 혼입 | Vitest `App.test.tsx` + `validate_code_rules.py` | `153줄`, `useCallback` 안정화, `AppHeader`/`AppFooter`/`useUrlDeepLink` 분리, `?paperId=4` 검증 | `PASS` |
| `frontend/src/shared/components/AppHeader.tsx` | `LOW` | 축4: 메타 상태별 렌더링 오류 | `App.test.tsx` + `tsc` | `54줄`, `loading`/`error`/`data` 분기 확인 | `PASS` |
| `frontend/src/shared/components/AppFooter.tsx` | `LOW` | 축4·7: Semantic Scholar 필수 귀속 URL 누락/탭내빙 | `AppFooter.test.tsx` + `App.test.tsx` | `https://www.semanticscholar.org/?utm_source=api`, `target="_blank" rel="noopener noreferrer"` | `PASS` |
| `frontend/src/shared/hooks/useUrlDeepLink.ts` | `MED` | 축3·4: 잘못된 `?paperId=` 수용, `history.state` 유실, `replaceState` 루프 | `useUrlDeepLink.test.ts` | `0`/`-5`/`abc`/`12abc`/초과 정수 차단, `window.history.state` 보존, `next !== current` 가드 | `FIXED` |
| `frontend/src/features/dependencytree/model/treeTypes.ts` | `MED` | 축4: `openapi.yaml` 대비 필수 필드 optional 드리프트 | `tsc --noEmit` + OpenAPI 대조 | `TreeMeta.{direction,truncationReasons,mainPathPaperIds}`·`TreeEdge.{citationStance,citationContexts}` 필수화 | `FIXED` |
| `frontend/src/features/dependencytree/api/treeApi.ts` | `LOW` | 축4: 엔드포인트·파라미터 범위 불일치 | OpenAPI 대조 + Vitest | `/related-works`, `/retraction-impact`, `AbortSignal` 전달 | `PASS` |
| `frontend/src/features/dependencytree/hooks/useDependencyTree.ts` | `MED` | 축3: 파라미터 변경/오류 시 이전 트리 잔류, Abort 후 late resolve 반영, 주경로 엣지 방향 역전 | `useDependencyTreeHooks.test.ts` | `setData(null)` + `aborted` 가드 추가, `BACKWARD`/`FORWARD` 모두 `#d97706` 강조 검증 (`203줄`) | `FIXED` |
| `frontend/src/features/dependencytree/hooks/useRelatedWorks.ts` | `MED` | 축3: Abort 후 late resolve 상태 오염 | `useDependencyTreeHooks.test.ts` | `.then()` 최상단 `if (controller.signal.aborted) return;` (`52줄`) | `FIXED` |
| `frontend/src/features/dependencytree/hooks/useRetractionImpact.ts` | `MED` | 축3: Abort 후 late resolve 상태 오염 | `useDependencyTreeHooks.test.ts` | `.then()` 최상단 `if (controller.signal.aborted) return;` (`52줄`) | `FIXED` |
| `frontend/src/features/dependencytree/components/DependencyTreePanel.tsx` | `MED` | 축3·4: `paperId=null` 시 포커스/간선 미초기화, 오류 시 이전 트리 노출, `220줄` 초과 | `DependencyTreePanel.test.tsx` | `197줄`, `null` 초기화, `direction` 변경 시 간선 카드 초기화, Paper 1→99 오류 시 스테일 트리 숨김 | `FIXED` |
| `frontend/src/features/dependencytree/components/TreeEdgeContextCard.tsx` | `LOW` | 축4: `edge=null`·빈 스니펫·누락 노드 제목 크래시 | `TreeEdgeContextCard.test.tsx` | `null` 반환, 4종 입장 배지, `#2`/`#1` 폴백 검증 | `PASS` |
| `frontend/src/features/dependencytree/components/RelatedWorksPanel.tsx` | `LOW` | 축3·4: `400ms` 타임아웃 경고 아래 "연관 없음" 모순 문구 | `RelatedWorksPanel.test.tsx` | `timedOut` 시 "타임아웃 강등으로 목록이 생략되었습니다." 표시 (`106줄`) | `FIXED` |
| `frontend/src/features/dependencytree/components/RetractionImpactPanel.tsx` | `LOW` | 축3·4·5: 타임아웃 모순 문구, 미사용 `@citelens-depends-on` | `RetractionImpactPanel.test.tsx` + `index_codebase.py` | `truncated` 빈 문구 교정, `CL-TRE-MDL-001` 제거 (`101줄`) | `FIXED` |
| `frontend/src/features/lens/model/lensTypes.ts` | `LOW` | 축4: `EvidenceSnippet` 필드 누락 | OpenAPI 대조 + `tsc` | `contextBefore`, `contextAfter`, `oaSourceUrl` 일치 | `PASS` |
| `frontend/src/features/lens/components/EvidenceJumpDrawer.tsx` | `MED` | 축4·7: XSS/`javascript:`/userinfo/후행 제어문자 URL, 포커스 복원 미비, `Escape` 리스너 누수 | `EvidenceJumpDrawer.test.tsx` | `trim()` 이전 제어문자 차단, `new URL()` 검증, `closeBtnRef` 포커스 이동/복원, 언마운트 정리 (`127줄`) | `FIXED` |
| `frontend/src/features/lens/components/PaperLensPanel.tsx` | `LOW` | 축4: 논문 전환 시 드로어 미종료 | `PaperLensPanel.test.tsx` | `paperId` 변경 시 `setJumpTarget(null)` 자동 닫힘 (`181줄`) | `PASS` |
| `frontend/src/styles/citelens.css` | `LOW` | 축4: `.cl-evidence-neighbor` WCAG 대비 미달(`4.27:1`) | 상대 휘도 계산 | `var(--cl-text-muted)` (`#59636e`, `#f6f8fa` 위 **`5.74:1 >= 4.5:1`**) | `FIXED` |
| `README.md` | `LOW` | 축5: 수치/S2 출처/문서 톤 드리프트 | 정적 검토 + 카운트 대조 | `v2.2`, `229개`, `Backend 108/108`, `Frontend 15 files / 32 passed`, S2 `utm_source=api` 명시 | `FIXED` |
| 테스트 파일 10종 (`App.test.tsx`, `DependencyTreePanel.test.tsx`, `RelatedWorksPanel.test.tsx`, `RetractionImpactPanel.test.tsx`, `TreeEdgeContextCard.test.tsx`, `EvidenceJumpDrawer.test.tsx`, `PaperLensPanel.test.tsx`, `AppFooter.test.tsx`, `useUrlDeepLink.test.ts`, `useDependencyTreeHooks.test.ts`) | `MED` | 축6: `localStorage` 오염, 훅/오류/경계 테스트 공백 | Vitest 실실행 | `15 files / 32 tests` 통과, RFC 7807 `ProblemDetail` 500 모킹 검증 | `FIXED` |
| `docs/code-map/modules/**` (신규 9 + 갱신 25) | `LOW` | 축5: `AUTO-INDEX` 드리프트, 미사용 선언 | `validate_code_rules.py --strict` + `index_codebase.py --check` | `229/229` 위반 0건, 드리프트 0건 | `FIXED` |

## 3. 발견 결함 및 수정 재검증 (Findings & Re-verification)

- **발견 결함 수 / 수정 완료 수 / 미해결 수:** `8 / 8 / 0` (`0 CRITICAL`, `0 HIGH`, `2 MEDIUM`, `6 LOW`)

| ID | 대상 파일 | 심각도 | 결함 내용 | 수정 조치 | 재검증 증거 |
| --- | --- | --- | --- | --- | --- |
| `F-01` | `useDependencyTree.ts`, `useRelatedWorks.ts`, `useRetractionImpact.ts` | `MED` | 파라미터 변경/오류 시 이전 트리 잔류 및 Abort 후 late resolve 상태 오염 | `setData(null)` 추가 + `.then()` 최상단 `aborted` 가드 | `useDependencyTreeHooks.test.ts` 및 `DependencyTreePanel.test.tsx` 통과 |
| `F-02` | `App.test.tsx` 외 테스트 9종 | `MED` | `localStorage` 초기화 누락 및 훅/오류/경계 테스트 공백 | `localStorage?.clear?.()`, 훅 테스트 2종 신설, 컴포넌트 테스트 6종 확장 | Vitest `15 files / 32 passed` |
| `F-03` | `treeTypes.ts`, `App.test.tsx` | `LOW` | `openapi.yaml` 필수 필드 5개가 TS에서 optional | `?` 제거 및 `App.test.tsx` 목 보완 | `tsc --noEmit` 0 errors |
| `F-04` | `citelens.css` | `LOW` | `.cl-evidence-neighbor` 대비 `4.27:1` (< WCAG AA `4.5:1`) | `var(--cl-text-muted)` (`5.74:1`) 변경 | 재감사 확인 |
| `F-05` | `RetractionImpactPanel.tsx`, `RelatedWorksPanel.tsx` | `LOW` | 타임아웃/절삭 시 "없음" 모순 문구 동시 출력 | 강등 상태 전용 안내 문구로 분기 | Vitest 검증 통과 |
| `F-06` | `EvidenceJumpDrawer.tsx`, `useUrlDeepLink.ts`, `DependencyTreePanel.tsx` | `LOW` | `trim()` 이전 제어문자 미검사, 포커스 복원 미비, `history.state` 유실, `null` 미초기화 | 선행 제어문자 루프, `closeBtnRef` 포커스 이동/복원, `window.history.state` 보존, `null` 초기화 | Vitest 검증 통과 |
| `F-07` | `RetractionImpactPanel.tsx`, `CL-TRE-CMP-006.md` | `LOW` | 미사용 `@citelens-depends-on: CL-TRE-MDL-001` | 선언 제거 및 인덱스 재동기화 | `index_codebase.py --check` 통과 |
| `F-08` | `README.md`, `RetractionImpactPanel.tsx` | `LOW` | 최신 테스트 수 및 입장 배지 색상 근거 보정 | `15 files / 32 passed`·`Backend 108/108` 반영, 반박 인용 비위험 색상(`warn`) 유지 | 재감사 확인 |

## 4. 독립 실행 증거 (Independent Execution Evidence)

### 9대 Zero-Trust Stage-Gate Audit 체크리스트 (`v2.2`)

1. **클린 빌드 및 패키징:** Backend `clean bootJar test --no-daemon` (`BUILD SUCCESSFUL in 39s`, `SUITES=29 TESTS=108 FAIL=0 ERR=0 SKIP=0`, 단일 `app.jar` 66M), Frontend `typecheck && lint && test && build` (`15 files / 32 passed`, `dist/assets/index-CUvy4Dv9.js 448.79 kB`).
2. **실런타임/실DB/실캐시:** `Testcontainers` PostgreSQL 16 + Redis 7 + MockMvc + WireMock(`V9` 제약 거부, `57014` 타임아웃, `404`/`405`/`400`, `200+429` 부분 실패) 통과 (`2026-12-28-01`).
3. **이중 아키텍처 & 원장 게이트:** `validate_code_rules.py --strict` (`229/229`), `index_codebase.py --check`, `ArchUnit` (`10/10`) 모두 위반 0건.
4. **API/스키마 계약 드리프트:** `openapi.yaml` (`0.8.0-v2.2`) ↔ Java DTO ↔ Frontend TS (`treeTypes.ts`, `lensTypes.ts`) 1:1 일치.
5. **보안/시크릿/안티패턴 위생:** Tracked 소스 시크릿/H2 실제 유출 **0건**, XSS/`javascript:`/`data:`/`vbscript:`/userinfo/제어문자 차단.
6. **핵심 경로 테스트 커버리지:** 신규 진입점/훅/UI 컴포넌트(100%) 자동화 테스트 연결 완료.
7. **증거 기록 및 Git 위생:** `.env`, `backend/bin/`, `backend/build/`, `node_modules/`, `frontend/dist/`, `docs/chat-raw/` 제외 확인.
8. **ADR ↔ 코드 일치:** `ADR-004` 분산 Redis 예산/락, `runtime-safety-and-resilience.md` `TransactionTemplate(REQUIRES_NEW)` 경계 준수.
9. **장애·폴백·복구 실실행:** `RelatedWorks` 400ms 타임아웃/비캐싱, `RetractionImpact` 100편 절삭/`57014` 시드 보존, S2 `200+429`/malformed JSON, 프론트엔드 Abort/HTTP 500/타임아웃 문구 실실행 검증 완료.

```text
# 1) 정적 검증 및 양방향 인덱스 (5abfcb3)
[OK] 코드 인덱스·문서 AUTO-INDEX·대시보드 메트릭이 모두 최신 상태입니다.
[OK] CiteLens 코드 규칙·문서·인덱스 검증 통과 (프로덕션 파일 229개, 등록 컴포넌트 229개)

# 2) 프론트엔드 전체 검증 (5abfcb3)
tsc --noEmit: 0 errors
eslint src: 0 errors, 0 warnings
vitest run: Test Files 15 passed (15), Tests 32 passed (32) (1.97s)
vite build: dist/assets/index-CUvy4Dv9.js 448.79 kB | gzip: 145.87 kB (671ms)

# 3) 백엔드 클린 빌드 및 테스트 (074bd37 이전 백엔드 동일 소스, task-3909)
BUILD SUCCESSFUL in 39s
SUITES=29 TESTS=108 FAIL=0 ERR=0 SKIP=0
backend/build/libs/app.jar (66M)

# 4) 독립 감사관 최종 판정 (f31e1e56-6620-402e-a107-f1b84fe4cb14)
PASS (0 unresolved) — all 8 findings (F-01..F-08) verified resolved with zero blocking regressions.
```

## 5. 최종 판정

- **미해결 결함:** `0건`
- **비차단 후속 노트:** `PaperLensPanel`의 `onClose` `useCallback` 메모이제이션, `useDependencyTreeHooks.test.ts` 매크로태스크 flush, `RetractionImpactPanel.test.tsx` `criticalDependency: true/false` 병행 표본.
- **결론:** `APPROVED` — `Stage 3 (v2.2)` Checkpoint 2 및 Zero-Trust Gate #2 최종 통과.
