---
id: CL-TRE-HOK-002
feature: dependencytree
layer: hooks
file: frontend/src/features/dependencytree/hooks/useTreeNavigationHistory.ts
reqs: [FR-301, FR-302]
pattern: DataHook
---

# CL-TRE-HOK-002 — useTreeNavigationHistory

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 의존성 트리 중심 논문의 방문 스택(`entries`, `index`)을 관리해 이전/다음/브레드크럼/처음으로 이동을 지원한다.
- **비책임 (Does NOT Own):** API 호출, 그래프 레이아웃, 노드 인스펙터 표시는 `useDependencyTree` 및 `DependencyTreePanel`에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `visit`, `updateTitle`, `goBack`, `goForward`, `goTo`, `resetToRoot`
- **불변식 (Invariants):** 과거 위치에서 새 논문을 방문(`visit`)하면 기존 forward 꼬리를 절삭하며, 동일 논문 연속 방문은 중복 엔트리를 쌓지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** History Stack Hook
- **선택 이유:** 트리 중심 전환(`pivot`)과 읽기 전용 포커스를 분리해 사용자가 인용 경로를 잃지 않고 앞뒤로 왕복할 수 있다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `DependencyTreePanel`(`CL-TRE-CMP-001`)에서 사용되며 `treeTypes`(`CL-TRE-MDL-001`)의 `TreeHistoryEntry`에 의존한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- React strict/batched 상태 업데이트에서 `goBack`/`goForward` 반환값을 참조할 때 동기 클로저 대신 `entries[index]`를 직접 계산하는 호출부 설계도 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (트리 이전/다음 탐색 스택)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-HOK-002`
- **소스 파일:** [`frontend/src/features/dependencytree/hooks/useTreeNavigationHistory.ts`](../../../../frontend/src/features/dependencytree/hooks/useTreeNavigationHistory.ts) (`109줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `hooks`
- **요구사항:** `FR-301`, `FR-302`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-CMP-001`](CL-TRE-CMP-001.md) — React Flow DAG·주경로·절삭 사유·인용 간선 문맥·노드 인스펙터 패널 (`dependencytree/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/dependencytree/hooks/useTreeNavigationHistory.test.ts`](../../../../frontend/src/features/dependencytree/hooks/useTreeNavigationHistory.test.ts)
<!-- AUTO-INDEX:END -->
