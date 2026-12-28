---
id: CL-TRE-HOK-003
feature: dependencytree
layer: hooks
file: frontend/src/features/dependencytree/hooks/useRelatedWorks.ts
reqs: [FR-304, NFR-02]
pattern: DataHook
---

# CL-TRE-HOK-003 — `useRelatedWorks`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Co-citation/Bibliographic Coupling 연관 논문 조회 상태(`data`, `loading`, `errorMessage`)와 `AbortController` 언마운트/전환 취소를 관리한다.
- **비책임 (Does NOT Own):** UI 레이아웃 렌더링 및 직접 URL 조립.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `paperId` 변경 시 이전 논문 `data`를 즉시 초기화해 스테일 표시를 차단한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `useDependencyTree`와 생명주기를 분리해 트리 탐색 중에도 독립적으로 캐시/타임아웃 상태를 표시한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-TRE-API-001`(`fetchRelatedWorks`)을 호출하며 `CL-TRE-CMP-005`(`RelatedWorksPanel`)가 소비한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `AbortSignal` 취소 오류는 사용자 에러 배너로 노출하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: Stage 3 (`v2.2`) 최초 작성 (`FR-304`, `NFR-02`)


<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-HOK-003`
- **소스 파일:** [`frontend/src/features/dependencytree/hooks/useRelatedWorks.ts`](../../../../frontend/src/features/dependencytree/hooks/useRelatedWorks.ts) (`52줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `hooks`
- **요구사항:** `FR-304`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-API-001`](CL-TRE-API-001.md) — 의존성 트리 DAG·연관 논문·철회 폭발 반경 조회 REST 클라이언트 (`dependencytree/api`, `code_import`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-CMP-005`](CL-TRE-CMP-005.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 패널 (`dependencytree/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/dependencytree/hooks/useDependencyTreeHooks.test.ts`](../../../../frontend/src/features/dependencytree/hooks/useDependencyTreeHooks.test.ts)
<!-- AUTO-INDEX:END -->
