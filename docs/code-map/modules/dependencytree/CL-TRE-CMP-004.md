---
id: CL-TRE-CMP-004
feature: dependencytree
layer: components
file: frontend/src/features/dependencytree/components/TreeEdgeContextCard.tsx
reqs: [FR-303]
pattern: PresentationalComponent
---

# CL-TRE-CMP-004 — `TreeEdgeContextCard`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 선택된 인용 간선의 입장 배지(`SUPPORTING`/`CONTRASTING`/`MENTIONING`/`UNCLASSIFIED`), 사유/가중치, 최대 2개 인용 문맥 스니펫을 표시한다.
- **비책임 (Does NOT Own):** 간선 선택 상태 소유 및 API 호출.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `edge === null`이면 렌더링하지 않는다(`null`). 스니펫이 비어 있으면 안내 문구를 출력한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `DependencyTreePanel.tsx`의 `220줄` 상한을 지키면서 인용 문맥 UI를 독립 테스트 가능 단위로 분리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-TRE-CMP-001`(`DependencyTreePanel`) 우측 패널에서 `selectedEdge`가 있을 때 마운트된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 직접 `fetch`/`axios` 금지, `220줄` 상한 유지.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: Stage 3 (`v2.2`) 최초 작성 (`FR-303`)


<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-CMP-004`
- **소스 파일:** [`frontend/src/features/dependencytree/components/TreeEdgeContextCard.tsx`](../../../../frontend/src/features/dependencytree/components/TreeEdgeContextCard.tsx) (`64줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `components`
- **요구사항:** `FR-303`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-CMP-001`](CL-TRE-CMP-001.md) — React Flow DAG·주경로·절삭 사유·인용 간선 문맥·노드 인스펙터 패널 (`dependencytree/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/dependencytree/components/DependencyTreePanel.test.tsx`](../../../../frontend/src/features/dependencytree/components/DependencyTreePanel.test.tsx)
- [`frontend/src/features/dependencytree/components/TreeEdgeContextCard.test.tsx`](../../../../frontend/src/features/dependencytree/components/TreeEdgeContextCard.test.tsx)
<!-- AUTO-INDEX:END -->
