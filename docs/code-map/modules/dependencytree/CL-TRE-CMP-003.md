---
id: CL-TRE-CMP-003
feature: dependencytree
layer: components
file: frontend/src/features/dependencytree/components/TreeNodeInspector.tsx
reqs: [FR-301, FR-302]
pattern: PresentationalComponent
---

# CL-TRE-CMP-003 — TreeNodeInspector

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 그래프에서 단일 클릭으로 포커스된 노드의 메타 정보, 현재 트리 내 선행/후속 직접 연결 노드 목록, 중심 전환(`이 논문 중심으로 트리 탐색`), 5축 관점 조회, 스크랩 액션을 표시한다.
- **비책임 (Does NOT Own):** API 조회 및 히스토리 스택 갱신은 `DependencyTreePanel` 및 상위 훅에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 타입:** `TreeNodeInspectorProps`, `TreeNodeInspector`
- **불변식 (Invariants):** 선행/후속 연결 판별은 방향 모드와 무관하게 원본 간선 `(citingPaperId → citedPaperId)` 의미를 사용한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Presentational Inspector Panel
- **선택 이유:** 노드 클릭 즉시 트리가 초기화되는 혼란을 막고, 관계 탐색 후 의도적 중심 이동을 유도한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `DependencyTreePanel`(`CL-TRE-CMP-001`)에서 렌더링되며 `treeTypes`(`CL-TRE-MDL-001`), `paperTypes`(`CL-PPR-MDL-001`)에 의존한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `onPivotRoot` 버튼은 현재 기준 논문(`node.paperId === seedPaperId`)일 때 중복 숨김 처리한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (의존성 트리 노드 인스펙터)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-CMP-003`
- **소스 파일:** [`frontend/src/features/dependencytree/components/TreeNodeInspector.tsx`](../../../../frontend/src/features/dependencytree/components/TreeNodeInspector.tsx) (`138줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `components`
- **요구사항:** `FR-301`, `FR-302`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-CMP-001`](CL-TRE-CMP-001.md) — React Flow DAG·주경로·절삭 사유·인용 간선 문맥·노드 인스펙터 패널 (`dependencytree/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
