---
id: CL-TRE-HOK-004
feature: dependencytree
layer: hooks
file: frontend/src/features/dependencytree/hooks/useRetractionImpact.ts
reqs: [FR-304]
pattern: DataHook
---

# CL-TRE-HOK-004 — `useRetractionImpact`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 기준 논문의 하위 1~3홉 철회 영향 반경 리포트 조회 상태와 `AbortController` 취소를 관리한다.
- **비책임 (Does NOT Own):** 영향 논문 UI 렌더링 및 직접 HTTP 호출.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `paperId` 또는 `hops` 변경 시 이전 요청을 취소하고 스테일 데이터를 초기화한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 훅 분리로 `RetractionImpactPanel`의 순수 프레젠테이션 책임을 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-TRE-API-001`(`fetchRetractionImpact`)을 호출하며 `CL-TRE-CMP-006`(`RetractionImpactPanel`)이 소비한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `hops` 범위는 `1~3` 정수만 전달한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: Stage 3 (`v2.2`) 최초 작성 (`FR-304`)


<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-HOK-004`
- **소스 파일:** [`frontend/src/features/dependencytree/hooks/useRetractionImpact.ts`](../../../../frontend/src/features/dependencytree/hooks/useRetractionImpact.ts) (`52줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `hooks`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-API-001`](CL-TRE-API-001.md) — 의존성 트리 DAG·연관 논문·철회 폭발 반경 조회 REST 클라이언트 (`dependencytree/api`, `code_import`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-CMP-006`](CL-TRE-CMP-006.md) — 기준 논문의 하위 1~3홉 인용 폭발 반경(Blast Radius) 분석 패널 (`dependencytree/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/dependencytree/hooks/useDependencyTreeHooks.test.ts`](../../../../frontend/src/features/dependencytree/hooks/useDependencyTreeHooks.test.ts)
<!-- AUTO-INDEX:END -->
