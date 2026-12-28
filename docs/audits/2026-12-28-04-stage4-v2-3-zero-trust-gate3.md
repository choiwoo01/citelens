# [2026-12-28-04] 적대적 차분 감사 리포트: Stage 4 (`v2.3`) Checkpoint 2 & Zero-Trust Gate #3

- **감사 일시:** 2026-12-28 23:43+09:00
- **기준 커밋 (`last_audited_commit`):** `86abaf0f4fd56b6a5870c16034f9deb567d0c608`
- **대상 커밋 (`HEAD`):** `c7e833c31a5ce87f0e175212d18f79bd4fd962c9` (CP2 구현 `85ee7dd` + 결함 수정 `c7e833c`)
- **발동 사유:** 고위험 경로 `1건`(`docs/api/openapi.yaml`), 프로덕션 파일 `14개`, 변경 줄 수 `+1218줄`, `Stage 4 (v2.3)` 마일스톤 전환 Gate #3
- **검토 원칙:** 전면 불신 (`Assume-Broken / Guilty-Until-Proven-Innocent`) — 모든 변동 파일 100% 대상, 읽기 전용 독립 감사 서브에이전트(`75d58259-c545-4817-8454-89d23e98fa08`) 2라운드 검증

---

## 1. 감사 범위

| 구분 | 파일 수 | 변경 줄 수 (`+add/-del`) | 비고 |
| --- | ---: | ---: | --- |
| High-Risk | `1` | `+7/-3` | `docs/api/openapi.yaml` (`409 Conflict` 및 태그 설명 최신화) |
| Production | `14` | `+1211/-...` | Frontend 10 신규 + 4 수정 (TS/TSX 전원 `<= 220줄`) |
| Tests | `6` | `6개 테스트 파일` | 신규 3(`PaperImportBar`, `DiffLensPanel`, `AuthorTrajectoryPanel`) + 수정 3 |
| Docs / Config | `35` | `README.md` + `citelens.css` + 문서 카드 33개 | 신규 문서 카드 10개 + 수정 4개 + 자동 동기화 21개 |

- `audit_tracker.py scope` 대상 파일 누락: **0건** (`56/56` 전수 검토 + 인덱스/CP1 감사 문서 `6개` 포함 `62개` 파일)
- Backend / SQL / `infra/` / `scripts/` 변동: **0건** (CP1 `86abaf0`에서 `SUITES=34 TESTS=173 PASS` 확정)

## 2. 전면 불신 공격 매트릭스

| 대상 파일 | 위험 등급 | 가정한 결함 (공격 시나리오 / 축) | 검증 방법 | 실실행 증거 | 판정 |
| --- | --- | --- | --- | --- | --- |
| `docs/api/openapi.yaml` | `HIGH` | 축4: `409 Conflict` 누락·Java DTO↔TS 필드 불일치·태그 설명 드리프트 | 전수 1:1 대조 + diff 감사 | 5개 엔드포인트·13개 스키마 일치, `409` 추가(L371/L457/L523), 태그 설명 갱신(`F-07`) | `FIXED` |
| `frontend/src/App.tsx` | `MED` | 축2/4/5: 비교 바구니 중복/상한 초과 레이스, 유입 논문 `Paper #id` 고착, 무한 루프, 220줄 초과 | 직접 감사 + `App.test.tsx` | 219줄(`<=220`), 함수형 업데이터 안전, `handleResolveCompareTitles` 변경 가드(`F-06`) | `FIXED` |
| `frontend/src/features/ingestion/model/ingestionTypes.ts` | `LOW` | 축4/5: 백엔드 DTO 및 열거 타입 불일치, `any` | OpenAPI/DTO 대조 + `tsc` | 13/13 필드 1:1 일치, `CL-PPR-MDL-001` 재사용, `any` 0건 | `PASS` |
| `frontend/src/features/ingestion/api/ingestionApi.ts` | `LOW` | 축3/4: 비-2xx 파싱 누락, `AbortSignal` 미전달 | 코드 검토 + 테스트 | `apiPostJson` 위임, RFC 7807 `ApiError` 전파 | `PASS` |
| `frontend/src/features/ingestion/hooks/usePaperImport.ts` | `MED` | 축2/3: 공백 제출 시 이전 성공 배너 잔존, Abort 레이스 | 코드 검토 + `PaperImportBar.test.tsx` | `if (!trimmed)` 내 `setResult(null)` 추가(`F-05`), 언마운트 abort 안전 | `FIXED` |
| `frontend/src/features/ingestion/components/PaperImportBar.tsx` | `LOW` | 축4/5/7: `fetch` 혼입, XSS, 허용 호스트 안내 불일치, `maxLength` 누락 | 코드 검토 + 정적 grep | `fetch` 0건, 5개 허용 호스트 안내 및 `maxLength={512}` 추가(`F-06`) | `FIXED` |
| `frontend/src/features/lens/model/diffAndTrajectoryTypes.ts` | `LOW` | 축4/5: 13개 인터페이스 필드·nullability 드리프트 | OpenAPI/DTO 대조 + `tsc` | 13/13 인터페이스 1:1 일치, `CL-LNS-MDL-001`/`CL-PPR-MDL-001` 재사용 | `PASS` |
| `frontend/src/features/lens/api/diffTrajectoryApi.ts` | `LOW` | 축3/4/7: `authorId` 인코딩 누락, `204` 오류 처리 | 코드 검토 + 테스트 | `encodeURIComponent(authorId)`, `allowEmpty=true` `204→null` | `PASS` |
| `frontend/src/features/lens/hooks/useDiffLens.ts` | `MED` | 축2/3: 바구니 변경 시 stale 매트릭스 덮어쓰기, 2편 미만 호출 | 코드 검토 + `DiffLensPanel.test.tsx` | `basketKey` abort+초기화, `<2` 네트워크 차단, `ApiError` 시 `data=null` | `PASS` |
| `frontend/src/features/lens/hooks/useAuthorTrajectory.ts` | `MED` | 축2/3: `paperId` 전환 시 로딩 플래그 고착, 이중 fetch | 코드 검토 + `AuthorTrajectoryPanel.test.tsx` | 이중 `AbortController`, 3개 로딩 플래그 초기화, `selectNonce` 단방향 흐름 | `PASS` |
| `frontend/src/features/lens/components/DiffLensPanel.tsx` | `MED` | 축4/5: `skippedEnqueuePaperIds` 단독 응답 침묵, `alreadyCompleted` 오표기 | 코드 검토 + `DiffLensPanel.test.tsx` | `lastAction` + `newlyQueuedCount`/`alreadyCompletedCount` 분리, 제외 안내(`F-01`) | `FIXED` |
| `frontend/src/features/lens/components/AuthorTrajectoryPanel.tsx` | `MED` | 축3/4: 일시 오류(`409`/`503`) 후 `궤적 생성` 재시도 버튼 소실, 공백 입력 무응답 | 코드 검토 + `AuthorTrajectoryPanel.test.tsx` | `!t.errorMessage` 제거(`F-08`), `manualError` `role="alert"`(`F-06`) | `FIXED` |
| `frontend/src/features/lens/components/PaperLensPanel.tsx` | `LOW` | 축2/4: `handleCloseDrawer` 참조 불안정 | 코드 검토 + 테스트 | `useCallback` 적용, 185줄(`<=220`), 5/5 테스트 통과 | `PASS` |
| `frontend/src/features/paper/components/PaperSearchPanel.tsx` | `LOW` | 축4/5: 반복 `+ 비교` 버튼 접근성 라벨 부족, 5편 상한 미차단 | 코드 검토 + `App.test.tsx` | `disabled={compareFull}` + 논문명 포함 `aria-label`(`F-06`) | `FIXED` |
| `frontend/src/shared/components/AppHeader.tsx` | `LOW` | 축4/5: 버전·부제 불일치 | 코드 검토 | `v2.3` 배지 및 설명 일치 | `PASS` |
| `frontend/src/styles/citelens.css` | `LOW` | 축4/7: 중복 `.cl-alert-info` 전역 오버라이드, WCAG 대비 미달 | grep + 대비율 검증 | 중복 블록 삭제(`F-04`, L336 단일 유지), 모든 토큰 `>= 5.19:1` | `FIXED` |
| `frontend/src/App.test.tsx` | `MED` | 축6: 신규 워크벤치 연결(`+ 비교`→`DiffLensPanel`) 미검증 | 테스트 실행 | `/authors` mock 및 `+ 비교`→`1 / 5편 선택` 검증 추가(`F-03`) | `FIXED` |
| `frontend/src/features/dependencytree/components/RetractionImpactPanel.test.tsx` | `LOW` | 축6: `criticalDependency: true` 미검증 | 테스트 실행 | `true`(`RESULT`)와 `false`(`METHODOLOGY`) 동시 검증 | `PASS` |
| `frontend/src/features/dependencytree/hooks/useDependencyTreeHooks.test.ts` | `LOW` | 축6: 마이크로태스크 플러시 부족 | 테스트 실행 | `setTimeout(0)` 매크로태스크 플러시 후 `data===null` 검증 | `PASS` |
| `frontend/src/features/ingestion/components/PaperImportBar.test.tsx` | `MED` | 축6: 비유효 `DocumentType` `'JOURNAL_ARTICLE'` 및 오류/옵션 미검증 | `tsc` + 테스트 실행 | `'RESEARCH_ARTICLE'` + `satisfies`, `generateEmbedding:false`, `503`/`502`/언마운트 검증(`F-02`, `F-03`) | `FIXED` |
| `frontend/src/features/lens/components/DiffLensPanel.test.tsx` | `MED` | 축6: `409`/`503`/제외 단독/캐시 미스/상한/콜백 누락 | `tsc` + 테스트 실행 | `satisfies DiffLensResponse`, `409`/`422`/`503`, `sec0_s1`, 전 분기 통과(`F-03`, `F-06`) | `FIXED` |
| `frontend/src/features/lens/components/AuthorTrajectoryPanel.test.tsx` | `MED` | 축6: `409`/`503`/`forceRefresh`/다중 저자/재조회 누락 | `tsc` + 테스트 실행 | `satisfies`, `forceRefresh:true`, `selectNonce`, `409`/`422`/`503`, `sec1_s3` 통과(`F-03`, `F-06`, `F-08`) | `FIXED` |
| `README.md` + 문서 카드 33개 (`CL-ING-*`, `CL-LNS-*`, `CL-PPR-*`, `CL-SHR-*`, `CL-TRE-*`, `CL-FLT-*`) | `LOW` | 축5/7: 수치 드리프트, 깨진 링크, 문서 톤/일정 라벨, 고아 문서 | `validate_code_rules.py --strict` + 독립 검증 | `285` 컴포넌트, `173/173` 백엔드, `18파일/42케이스` 프론트 일치, `Week`·금지어 `0건` | `PASS` |

## 3. 발견 결함 및 수정 재검증

- **발견 결함 수 / 수정 완료 수 / 미해결 수:** `8 / 8 / 0` (`CRITICAL 0`, `HIGH 0`, `MEDIUM 3`, `LOW 5` — `F-08` 포함)

| ID | 대상 파일 | 심각도 | 결함 내용 | 수정 조치 | 재검증 증거 |
| --- | --- | --- | --- | --- | --- |
| `F-01` | `DiffLensPanel.tsx` | `MEDIUM` | `skippedEnqueuePaperIds` 단독 응답 시 배너 미표시, `alreadyCompleted` 오표기, 미분석 0건 무피드백 | `lastAction` 추적 및 `newlyQueuedCount`/`alreadyCompletedCount`/제외 ID 분리 안내 | `DiffLensPanel.test.tsx` 통과 + Round-2 감사 `RESOLVED` |
| `F-02` | `PaperImportBar.test.tsx` | `MEDIUM` | 비유효 `DocumentType` 리터럴 `'JOURNAL_ARTICLE'` 사용 | `'RESEARCH_ARTICLE'` 교체 및 3개 신규 테스트 `satisfies` 타입 검증 적용 | `tsc --noEmit` + Round-2 감사 `RESOLVED` |
| `F-03` | 4개 Frontend 테스트 | `MEDIUM` | `409`/`503`/`forceRefresh`/`generateEmbedding:false`/제외 단독/`+ 비교` 연결 미검증 | 4개 테스트 파일 전수 보강 | `vitest run` `18/18` (`42/42`) 통과 + Round-2 감사 `RESOLVED` |
| `F-04` | `citelens.css` | `LOW` | `.cl-alert-info` 중복 규칙이 기존 고대비 스타일(L336) 오버라이드 | 중복 6줄 제거 | `grep -n cl-alert-info` 1건(L336) + Round-2 감사 `RESOLVED` |
| `F-05` | `usePaperImport.ts` | `LOW` | 공백 재제출 시 이전 성공 배너(`result`)가 오류 알림과 공존 | `if (!trimmed)` 분기에서 `setResult(null)` 호출 | `PaperImportBar.test.tsx` 통과 + Round-2 감사 `RESOLVED` |
| `F-06` | `App.tsx`, `AuthorTrajectoryPanel.tsx`, `PaperImportBar.tsx`, `PaperSearchPanel.tsx`, 테스트 2개 | `LOW` | 유입 논문 `Paper #id` 고착, 공백 수동 조회 무응답, 허용 호스트·`maxLength` 누락, 반복 버튼 `aria-label` 미구분, 비표준 테스트 `sentenceId` | `handleResolveCompareTitles`, `manualError`, 5개 호스트+`maxLength={512}`, 논문명 `aria-label`, `sec0_s1`/`sec1_s3` 적용 | Round-2 감사 `RESOLVED` (무한 루프 정적 안전 확인) |
| `F-07` | `docs/api/openapi.yaml` | `LOW` | `Lens`/`Ingestion` 태그 설명에 `FR-403~404`/`FR-103` 미반영 | 두 태그 설명 최신화 | Round-2 감사 `RESOLVED` |
| `F-08` | `AuthorTrajectoryPanel.tsx` | `LOW` | 확장 `409` 테스트에서 일시 오류 발생 시 `궤적 생성` 재시도 버튼이 숨겨지는 UX 결함 발견 | L92 `&& !t.errorMessage` 조건 제거 | `AuthorTrajectoryPanel.test.tsx` (`409→422→503`) 통과 + Round-2 감사 `RESOLVED` |

## 4. 독립 실행 증거

```text
# 1) 정적 OOP·계층·문서·인덱스 검증 (task-4554)
validate_code_rules.py --strict
-> [OK] CiteLens 코드 규칙·문서·인덱스 검증 통과 (프로덕션 파일 285개, 등록 컴포넌트 285개)
index_codebase.py --check
-> [OK] 코드 인덱스·문서 AUTO-INDEX·대시보드 메트릭이 모두 최신 상태입니다.

# 2) Frontend 전체 타입체크·린트·테스트·프로덕션 빌드 (task-4554)
npm --prefix frontend run typecheck && npm --prefix frontend run lint && npm --prefix frontend test && npm --prefix frontend run build
-> tsc --noEmit (0 errors)
-> eslint src (0 errors, 0 warnings)
-> Test Files 18 passed (18), Tests 42 passed (42)
-> dist/index.html 0.44 kB, dist/assets/index-BBWRUC_P.css 26.38 kB, dist/assets/index-Di7cwvxT.js 467.65 kB (built in 755ms)

# 3) Backend (CP1 86abaf0 기준, CP2 내 backend/ 변경 0건)
JUnit XML 확인: suites=34, tests=173, fails=0, skipped=0 (app.jar 66M)

# 4) 독립 읽기 전용 서브에이전트(75d58259-c545-4817-8454-89d23e98fa08) Round-2 판정
-> PASS (0 unresolved) — 8/8 findings (F-01..F-08) RESOLVED, 0 new regressions
```

- **향후 참고(비차단):** `App.tsx`가 `219/220`줄(`DiffLensPanel.tsx` `210/220`줄)에 근접해 다음 수정 시 비교 바구니 상태를 `useCompareBasket` 훅으로 분리 권장.

## 5. 최종 판정

- **미해결 결함:** `0건`
- **결론:** `APPROVED` — `Stage 4 (v2.3)` Checkpoint 1(`23/23`) 및 Checkpoint 2 / Zero-Trust Gate #3(`8/8`) 전수 적대적 감사를 통과함
