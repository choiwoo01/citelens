---
id: CL-TRE-HOK-001
feature: dependencytree
layer: hooks
file: frontend/src/features/dependencytree/hooks/useDependencyTree.ts
reqs: [FR-301, FR-302, NFR-02]
pattern: DataHook
---

# CL-TRE-HOK-001 — `useDependencyTree.ts`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 선택된 `paperId`/`hops`에 대한 트리 조회, AbortController 취소 처리, `@dagrejs/dagre` 좌→우 레이아웃 및 `@xyflow/react` `Node`/`Edge` 변환, `readingOrderRank` 정렬.
- **비책임 (Does NOT Own):** JSX 캔버스 렌더링 및 직접 `fetch` 호출.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `useDependencyTree(paperId, hops)`
- **불변식 (Invariants):** `paperId === null`일 때 네트워크 요청을 발생시키지 않는다. `RETRACTED`/`CONCERN_FLAGGED`/`PREPRINT` 상태별 시각 스타일 구분.
- **실패 / 예외 정책:** 취소 예외 무시, 그 외 오류 메시지 반환.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** DataHook + Layout Mapper
- **선택 이유:** 그래프 배치 연산을 `useMemo`로 격리하고 뷰 컴포넌트를 가볍게 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-TRE-API-001`을 호출하고 `CL-TRE-CMP-001`에 그래프 데이터를 제공한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `paperId === null` 가드 제거 시 초기 마운트 불필요 fetch 및 `App.test.tsx` 실패가 발생한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-301`, `FR-302`, `NFR-02`)
- `2026-12-28`: Stage 3 (`v2.2`) SPC 주경로 강조·선택 간선 강조·인용 입장 라벨 표시 추가 (`FR-303`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-HOK-001`
- **소스 파일:** [`frontend/src/features/dependencytree/hooks/useDependencyTree.ts`](../../../../frontend/src/features/dependencytree/hooks/useDependencyTree.ts) (`203줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `hooks`
- **요구사항:** `FR-301`, `FR-302`, `FR-303`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)
- [`CL-TRE-API-001`](CL-TRE-API-001.md) — 의존성 트리 DAG·연관 논문·철회 폭발 반경 조회 REST 클라이언트 (`dependencytree/api`, `code_import`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-CMP-001`](CL-TRE-CMP-001.md) — React Flow DAG·주경로·절삭 사유·인용 간선 문맥·노드 인스펙터 패널 (`dependencytree/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/dependencytree/hooks/useDependencyTreeHooks.test.ts`](../../../../frontend/src/features/dependencytree/hooks/useDependencyTreeHooks.test.ts)
<!-- AUTO-INDEX:END -->
