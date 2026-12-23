---
id: CL-TRE-CMP-001
feature: dependencytree
layer: components
file: frontend/src/features/dependencytree/components/DependencyTreePanel.tsx
reqs: [FR-301, FR-302]
pattern: PresentationalComponent
---

# CL-TRE-CMP-001 — `DependencyTreePanel.tsx`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 탐색 깊이(`1~3홉`) 선택, 메타 배지, 조상 **철회/우려/프리프린트 오염 경고 배너**, `@xyflow/react` DAG 캔버스, 위상 정렬 추천 읽기 순서 목록 렌더링.
- **비책임 (Does NOT Own):** 그래프 레이아웃 계산 및 직접 HTTP 호출.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `DependencyTreePanel({ paperId, onSelectPaper })`
- **불변식 (Invariants):** `retractedAncestorCount > 0`이면 `role="alert"` 빨간 경고 배너 표시. 노드 또는 읽기 순서 클릭 시 `onSelectPaper(id)` 호출.
- **실패 / 예외 정책:** API 오류 시 `role="alert"` 출력.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** PresentationalComponent
- **선택 이유:** jsdom 테스트에서 `@xyflow/react` 모킹만으로 전체 배너·목록 로직을 검증할 수 있다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-TRE-HOK-001`을 소비하고 `App.tsx`(`CL-SHR-CMP-001`)가 마운트한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 직접 `fetch`/`axios` 금지, `220줄` 상한 유지.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-301`, `FR-302`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-CMP-001`
- **소스 파일:** [`frontend/src/features/dependencytree/components/DependencyTreePanel.tsx`](../../../../frontend/src/features/dependencytree/components/DependencyTreePanel.tsx) (`215줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `components`
- **요구사항:** `FR-301`, `FR-302`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)
- [`CL-TRE-CMP-002`](CL-TRE-CMP-002.md) — 의존성 트리 방향 설명·시각 범례·접이식 사용 가이드 컴포넌트 (`dependencytree/components`, `code_import`)
- [`CL-TRE-CMP-003`](CL-TRE-CMP-003.md) — 선택 노드 상세 인스펙터(메타·선행/후속 연결 목록·중심 탐색·관점/스크랩 액션) (`dependencytree/components`, `code_import`)
- [`CL-TRE-HOK-001`](CL-TRE-HOK-001.md) — 선행/후속 의존성 트리 조회 및 Dagre 좌→우 레이아웃·포커스 강조 훅 (`dependencytree/hooks`, `code_import`)
- [`CL-TRE-HOK-002`](CL-TRE-HOK-002.md) — 의존성 트리 브라우저형 이전/다음 탐색 스택 및 경로 브레드크럼 훅 (`dependencytree/hooks`, `code_import`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 선행 의존성 트리 DAG 노드·간선·오염 경고 메타 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](../shared/CL-SHR-CMP-001.md) — CiteLens v2.0 통합 셸(메타 + 프리셋 적용 + 검색 + 트리 + 5축 관점 + 연구 노트) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/dependencytree/components/DependencyTreePanel.test.tsx`](../../../../frontend/src/features/dependencytree/components/DependencyTreePanel.test.tsx)
<!-- AUTO-INDEX:END -->
