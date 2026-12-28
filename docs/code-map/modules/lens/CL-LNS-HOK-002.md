---
id: CL-LNS-HOK-002
feature: lens
layer: hooks
file: frontend/src/features/lens/hooks/useDiffLens.ts
reqs: [FR-403]
pattern: CustomHook
---

# CL-LNS-HOK-002 — Diff Lens 비교 매트릭스·종합·큐잉 훅

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 선택된 논문 ID 배열(`2~5편`)에 대해 0-LLM 매트릭스 조회, 종합 분석 요청, 미분석 논문 Outbox 일괄 큐잉과 `AbortController` 취소·상태 초기화를 관리한다.
- **비책임 (Does NOT Own):** 비교 바구니 목록 자체의 저장(`App.tsx` 소유)과 테이블 렌더링(`DiffLensPanel` 소유)은 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `MAX_COMPARE_PAPERS = 5`, `useDiffLens(paperIds, onBasketNotice?)` → `{ data, loading, errorMessage, runMatrix, runSynthesis, enqueueMissing }`.
- **불변식 (Invariants):** `basketKey`(`paperIds.join(',')`)가 바뀌면 진행 중 요청을 abort하고 `data`, `errorMessage`, `loading`을 즉시 초기화한다. 2편 미만 요청은 네트워크 호출 없이 안내 오류로 차단한다.
- **실패 / 예외 정책:** `ApiError` 수신 시 `data`를 `null`로 비우고 `problem.detail || problem.title`을 반환한다. 취소된 요청의 응답·오류는 무시한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** CustomHook (비동기 상태 캡슐화)
- **선택 이유:** 3가지 실행 모드(`runMatrix`, `runSynthesis`, `enqueueMissing`)를 단일 `executeCompare` 헬퍼로 합성해 중복을 제거하고 취소 레이스를 방지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-LNS-API-002`, `CL-LNS-MDL-002`, `CL-SHR-API-001`을 호출하며 `CL-LNS-CMP-003`이 소비한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 호출부는 `paperIds` 배열 참조가 매 렌더마다 불필요하게 바뀌지 않도록 `useMemo`로 전달한다. `basketKey` 변경 effect가 기존 stale 매트릭스 잔상을 제거하는 핵심 불변식이다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-403`, Stage 4 v2.3)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-HOK-002`
- **소스 파일:** [`frontend/src/features/lens/hooks/useDiffLens.ts`](../../../../frontend/src/features/lens/hooks/useDiffLens.ts) (`81줄`, `ts`)
- **Bounded Context / Layer:** `lens` / `hooks`
- **요구사항:** `FR-403`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-API-002`](CL-LNS-API-002.md) — Diff Lens 비교·종합 및 저자 목록·관점 진화 궤적 REST API 클라이언트 (`lens/api`, `code_import`)
- [`CL-LNS-MDL-002`](CL-LNS-MDL-002.md) — Diff Lens 5축 비교 매트릭스·종합 및 저자 관점 진화 궤적 OpenAPI 1:1 타입 정의 (`lens/model`, `code_import`)
- [`CL-SHR-API-001`](../shared/CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-CMP-003`](CL-LNS-CMP-003.md) — 다중 논문(2~5편) 5축 비교 매트릭스·합의/상충/연구 공백 종합·Outbox 일괄 큐잉 패널 (`lens/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
