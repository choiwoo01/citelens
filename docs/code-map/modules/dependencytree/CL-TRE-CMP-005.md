---
id: CL-TRE-CMP-005
feature: dependencytree
layer: components
file: frontend/src/features/dependencytree/components/RelatedWorksPanel.tsx
reqs: [FR-304, NFR-02]
pattern: PresentationalComponent
---

# CL-TRE-CMP-005 — `RelatedWorksPanel`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Co-citation(`Prior Works`) 및 Bibliographic Coupling(`Derivative Works`) 추천 목록, Redis 캐시 적중 배지, 400ms 강등 폴백 경고를 렌더링한다.
- **비책임 (Does NOT Own):** 직접 HTTP 호출 및 연관 점수 계산.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `timedOutFallback === true`이면 `role="status"` 강등 경고 배너를 노출하고, 논문 클릭 시 `onSelectPaper(paperId)`를 호출한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `DependencyTreePanel.tsx` 외부 독립 카드로 분리해 결합도를 낮추고 `220줄` 상한을 준수했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-TRE-HOK-003`(`useRelatedWorks`)을 소비하고 `CL-SHR-CMP-001`(`App.tsx`)이 마운트한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 직접 `fetch`/`axios` 금지.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: Stage 3 (`v2.2`) 최초 작성 (`FR-304`, `NFR-02`)


<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-CMP-005`
- **소스 파일:** [`frontend/src/features/dependencytree/components/RelatedWorksPanel.tsx`](../../../../frontend/src/features/dependencytree/components/RelatedWorksPanel.tsx) (`106줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `components`
- **요구사항:** `FR-304`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-HOK-003`](CL-TRE-HOK-003.md) — Co-citation/Bibliographic Coupling 연관 논문 조회 및 AbortController 정리 훅 (`dependencytree/hooks`, `code_import`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](../shared/CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/dependencytree/components/RelatedWorksPanel.test.tsx`](../../../../frontend/src/features/dependencytree/components/RelatedWorksPanel.test.tsx)
<!-- AUTO-INDEX:END -->
