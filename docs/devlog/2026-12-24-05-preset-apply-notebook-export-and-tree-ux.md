# 2026-12-24 (05) — 프리셋→검색 자동 적용 · 연구 노트(복사/다운로드) · 의존성 트리 가이드/인스펙터/양방향 탐색

- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 마일스톤:** `v2.0` 사용자 탐색 워크플로우 UX 고도화
- **관련 요구사항:** `FR-101`, `FR-201`, `FR-202`, `FR-203`, `FR-301`, `FR-302`, `FR-401`, `NFR-02`

---

## 1. 작업 목표
- 사용자가 요청한 3가지 탐색 UX 개선을 Agent-First OOP · 파일 크기 상한 · 양방향 인덱싱 규칙을 준수해 구현하고, 실DB·실캐시·라이브 Gemini(크레딧 복구 확인) 환경에서 성능과 동작을 실측 기록한다.
  1. **`FR-201` 프리셋 조건 → `FR-101` 검색창 그대로 적용** 버튼 연동
  2. **필터 맥락 포함 논문 열람·스크랩 기록 + Markdown/BibTeX/CSV/JSON 복사·다운로드(`ResearchNotebook`)**
  3. **의존성 트리(`FR-301`·`FR-302`) 직관 가이드·범례 + 노드 선택 인스펙터 + 이전/다음 방문 히스토리 + 선행(`BACKWARD`)/후속(`FORWARD`) 방향 전환**

---

## 2. 채팅 Q&A 및 의사결정 로그
- **사용자 질문:** `FR-201~203`과 `FR-101`의 역할 차이 확인 → *"이 프리셋 조건을 아래 FR-101 검색창에 그대로 적용 버튼, 필터로 본 논문 기록·다운로드/복사, 의존성 트리 직관 가이드·노드 선택 기능·이전/이후 이동, 크레딧 충전 완료"* 요청.
- **사용자 추가 요청:** *"브라우저 기능으로 테스트하고 캡처나 성능 기록을 남겨줘."*
- **핵심 설계 결정:**
  - `BACKWARD`/`FORWARD` 인용 방향 전환은 기존 `idx_citation_edges_reverse_covering (cited_paper_id, citing_paper_id)` 인덱스를 그대로 재사용해 추가 DDL 없이 구현하고, Redis 캐시 키를 `citelens:tree:v2:<id>:<dir>:<hops>:<maxNodes>`로 버전 분리.
  - `PaperSearchPanel`이 220줄 상한을 넘지 않도록 필터 폼과 적용 프리셋 배지를 `PaperSearchFilters`(`CL-PPR-CMP-002`)로 분리.
  - `ResearchNotebook`은 별도 DB 테이블 없이 `localStorage`(`citelens.researchNotebook.v1`) 영속 + 순수 불변 리듀서(`researchNotebook.ts`) + 순수 포맷터(`researchNotebookExport.ts`)로 분리.
  - 노드 단일 클릭은 트리를 파괴하지 않고 `TreeNodeInspector`를 여는 포커스로, 더블클릭 또는 `이 논문 중심으로 트리 탐색` 버튼을 의도적 루트 전환(`pivot` + 방문 스택 적재)으로 분리.
  - `browser` 서브에이전트가 WSL2 환경의 Chrome `DevToolsActivePort` 부재로 `BLOCKED`를 반환하여, 우회하지 않고 상태를 투명 기록한 뒤 실제 Vite 프록시(`http://localhost:5173`) + 라이브 Gemini API E2E 성능·토큰 실측치를 [벤치마크 리포트](../../benchmarks/2026-12-24-02-live-ui-browser-and-perf-report.md)에 저장.

---

## 3. 구현 및 변경 내역
- **Backend (`dependencytree` 양방향 지원, `<= 250`줄 준수):**
  - 신규 `TreeDirection.java` (`CL-TRE-DOM-006`) + 문서 카드
  - 갱신: `DependencyTreeGraph.java`, `DependencyTreePruner.java`, `CitationSubgraphQueryPort.java`, `JdbcCitationSubgraphAdapter.java`, `DependencyTreeCachePort.java`, `RedisDependencyTreeCacheAdapter.java`, `GetDependencyTreeUseCase.java`, `GetDependencyTreeHandler.java`, `DependencyTreeController.java`, `DependencyTreeResponseDto.java`, `docs/api/openapi.yaml`
  - 테스트: `DependencyTreeAndExp03IntegrationTest.java` (`FORWARD` 조회·Redis HIT·`EXPLAIN (ANALYZE, BUFFERS)` 검증 추가)
- **Frontend — 프리셋 적용 (`paper` / `filterassist`):**
  - 신규 `PaperSearchFilters.tsx` (`CL-PPR-CMP-002`) + 문서 카드
  - 갱신: `paperTypes.ts`, `paperApi.ts`, `usePaperSearch.ts`, `PaperSearchPanel.tsx`, `FilterAssistPanel.tsx`
- **Frontend — 연구 노트 & 내보내기 (`shared`):**
  - 신규: `researchNotebook.ts` (`CL-SHR-MDL-002`), `researchNotebookExport.ts` (`CL-SHR-MDL-003`), `useResearchNotebook.ts` (`CL-SHR-HOK-002`), `ResearchNotebookPanel.tsx` (`CL-SHR-CMP-002`) + 각 문서 카드
  - 갱신: `PaperLensPanel.tsx` (`onLensLoaded`, `★ 스크랩`, `관점 MD 복사`), `App.tsx` 통합 조립
- **Frontend — 의존성 트리 UX (`dependencytree`):**
  - 신규: `useTreeNavigationHistory.ts` (`CL-TRE-HOK-002`), `DependencyTreeGuide.tsx` (`CL-TRE-CMP-002`), `TreeNodeInspector.tsx` (`CL-TRE-CMP-003`) + 각 문서 카드
  - 갱신: `treeTypes.ts`, `treeApi.ts`, `useDependencyTree.ts` (`MarkerType.ArrowClosed`, 좌→우 방향 정렬, 포커스 강조), `DependencyTreePanel.tsx`
- **Frontend 테스트 추가·갱신:** `researchNotebookExport.test.ts`, `useTreeNavigationHistory.test.ts`, `FilterAssistPanel.test.tsx`, `PaperSearchPanel.test.tsx`, `DependencyTreePanel.test.tsx`

---

## 4. 검증 및 수치
- **거버넌스 · 양방향 인덱스:** `index_codebase.py --sync` · `validate_code_rules.py --strict` · `index_codebase.py --check` (**`179/179` 컴포넌트**, 드리프트/위반 `0건`, 40개 파일 자동 동기화)
- **Frontend (`Node v26.15.1`):** `typecheck` · `eslint` · `vitest run` **`8 files / 16 passed` (`1.19s`)** · `vite build` (`dist/assets/index-CCqvVMXZ.js 434.00 kB / gzip 141.81 kB`)
- **Backend (`Gradle 8.11.1`, `Testcontainers`):** `clean bootJar test --no-daemon` **`BUILD SUCCESSFUL` (`32s`)**, **`82/82 passed` (`ArchUnit 10/10`)**
  - `BACKWARD` CTE: `Index Only Scan using idx_citation_edges_forward_top_m`, `shared hit=40`, **`0.071 ms`** (`n_plus_1 124건 16.29ms → 1건 0.64ms`)
  - `FORWARD` CTE: `Index Scan using idx_citation_edges_reverse_covering`, `shared hit=50`, **`0.118 ms`**
- **라이브 E2E 실측 (`http://localhost:5173`, 실제 Gemini API 활성) — 상세: [벤치마크 리포트](../../benchmarks/2026-12-24-02-live-ui-browser-and-perf-report.md):**
  - `citelens-api`: **`Healthy` (`6.3s`)**
  - `FilterAssist` (실제 `gemini-3.5-flash-lite`, `degraded=false`): Cold `2,405.59 ms` → Warm Redis HIT **`21.57 ms`** (**111.5×, -99.1%**)
  - 프리셋 적용 `FR-101` 검색: **`7.34 ms`**
  - 트리 `BACKWARD` (`seed=4, hops=2`): Cold `11.89 ms` → Warm **`8.29 ms`**
  - 트리 `FORWARD` (`seed=4, hops=2`): Cold `5.34 ms` → Warm **`3.27 ms`** (`nodes=3, edges=2`)
  - `Lens ABSTRACT_FALLBACK` (`seed=4`, 실제 `gemini-helium`): **`4,142.12 ms` (`DONE`, `prompt_tokens=1,873`, `completion_tokens=943`)**, `GET /lens` `25.13 ms` (**5축 전원 검증, `omitted=[]`**)
- **브라우저 서브에이전트:** WSL2 환경에 Chrome `DevToolsActivePort` 부재로 `BLOCKED` (우회 없이 리포트 기록).

---

## 5. 브라우저 테스트 피드백 후속 수정 (`Maximum update depth` · `204 No Content` · 분석 액션 카드)
- **사용자 브라우저 발견 사항:**
  1. `GET /api/v1/papers/2,3/lens` → `404 (Not Found)` 콘솔 로그 (미분석 논문) → *"관점을 바로 분석할 수 있게 하는 게 좋지 않을까?"*
  2. `Warning: Maximum update depth exceeded` (`PaperLensPanel` ↔ `App`, 1,000회)
- **원인 및 4중 해결:**
  - **무한 재렌더링 버그:** `App.tsx`가 매 렌더링마다 새 `notebook` 객체에 의존하는 `useCallback`을 내려주고, `PaperLensPanel` `useEffect`가 `attachLens`를 호출하며, `attachLensToNotes`가 변경 없어도 매번 `notes.map(...)` 새 배열을 반환해 루프가 발생. → ① `researchNotebook.ts` `attachLensToNotes`/`attachTreeToNotes` 동등성 no-op 참조 보존, ② `App.tsx` 안정 개별 콜백 구조 분해, ③ `PaperLensPanel` `lastNotifiedRef` 중복 호출 차단, ④ `App.test.tsx` 무한 루프 회귀 테스트 추가.
  - **미분석 콘솔 `404` 제거 & 액션 카드:** `GetPaperLensUseCase` → `Optional<PaperLens>` 반환, `PaperLensController` `?allowEmpty=true` 시 **`204 No Content`**(기본 `false`는 기존 `404` 유지), `httpClient.ts` `apiGetJsonOptional`, `lensApi.ts` `fetchPaperLensOptional`, `PaperLensPanel.tsx`에 **`지금 초록 빠른 분석 실행`** / **`본문 근거 검증 분석 실행`** 액션 카드 및 **`미분석 논문 자동 초록 분석`** 토글(크레딧 보호를 위해 기본 OFF) 추가.
- **재검증 수치:**
  - 거버넌스: `validate_code_rules.py --strict` · `index_codebase.py --check` (`179/179`, 드리프트 `0건`)
  - Frontend: `typecheck` · `eslint` · `vitest run` **`8 files / 18 passed` (`1.19s`, `Maximum update depth` `0건`)** · `vite build` (`436.08 kB / gzip 142.30 kB`)
  - Backend: `clean bootJar test --no-daemon` **`83/83 passed` (`31s`, `ArchUnit 10/10`)**
  - 라이브 `citelens-api`: **`Healthy` (`6.3s`)**, 미분석 `/api/v1/papers/99999/lens?allowEmpty=true` → **`204`**, 기본 → **`404`**, 분석 완료 `/api/v1/papers/4/lens?allowEmpty=true` → **`200`** (`paper_lenses`에 논문 `2, 4, 7` 저장 확인)

---

## 6. 다음 작업 (Next Step)
- [ ] 사용자가 `http://localhost:5173`을 새로고침해 `Maximum update depth` 오류·`404` 콘솔 소음 해소와 액션 카드/자동 분석 토글 동작 확인
- [ ] 필요 시 Chrome `chrome://inspect/#remote-debugging` (`--browserUrl=http://127.0.0.1:9222`) 설정 후 브라우저 캡처 재실행
