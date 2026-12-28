---
id: CL-TRE-CMP-002
feature: dependencytree
layer: components
file: frontend/src/features/dependencytree/components/DependencyTreeGuide.tsx
reqs: [FR-301, FR-302]
pattern: PresentationalComponent
---

# CL-TRE-CMP-002 — DependencyTreeGuide

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 현재 탐색 방향(`BACKWARD`/`FORWARD`)에 맞는 한 줄 핵심 설명, 신뢰 등급/간선 시각 범례, 접이식 사용 가이드를 제공한다.
- **비책임 (Does NOT Own):** 그래프 렌더링, API 조회, 히스토리 상태 관리는 `DependencyTreePanel` 및 훅에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 타입:** `DependencyTreeGuideProps`, `DependencyTreeGuide`
- **불변식 (Invariants):** 색상은 `useDependencyTree`의 `STATUS_STYLE`과 일치시킨다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Presentational Component
- **선택 이유:** 사용자 안내 문구와 범례를 분리해 `DependencyTreePanel`의 가독성과 220줄 상한을 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `DependencyTreePanel`(`CL-TRE-CMP-001`)에서 렌더링되며 `TreeDirection`(`CL-TRE-MDL-001`)에 의존한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 노드 색상이나 간선 규칙 변경 시 본 범례도 동일하게 동기화한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (의존성 트리 직관 가이드 및 범례)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-CMP-002`
- **소스 파일:** [`frontend/src/features/dependencytree/components/DependencyTreeGuide.tsx`](../../../../frontend/src/features/dependencytree/components/DependencyTreeGuide.tsx) (`60줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `components`
- **요구사항:** `FR-301`, `FR-302`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-CMP-001`](CL-TRE-CMP-001.md) — React Flow DAG·주경로·절삭 사유·인용 간선 문맥·노드 인스펙터 패널 (`dependencytree/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
