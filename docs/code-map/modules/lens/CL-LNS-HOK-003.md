---
id: CL-LNS-HOK-003
feature: lens
layer: hooks
file: frontend/src/features/lens/hooks/useAuthorTrajectory.ts
reqs: [FR-404]
pattern: CustomHook
---

# CL-LNS-HOK-003 — 논문 소속 저자 및 저자 관점 궤적 조회·생성 훅

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 선택 논문 소속 저자 목록 조회, 저자 선택 시 `204` 무소음 궤적 조회, 수동 Author ID 재조회(`selectNonce`), 궤적 생성/강제 갱신 요청과 이중 `AbortController` 수명주기를 관리한다.
- **비책임 (Does NOT Own):** 타임라인 DOM 렌더링과 논문 선택 전역 상태 변경은 `AuthorTrajectoryPanel` 및 상위 셸에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `useAuthorTrajectory(paperId)` → `{ authors, selectedAuthorId, trajectory, loadingAuthors, loadingTrajectory, generating, notYetGenerated, errorMessage, selectAuthor, runGenerate }`.
- **불변식 (Invariants):** `paperId` 변경 시 양쪽 `AbortController`를 모두 취소하고 `loadingAuthors`, `loadingTrajectory`, `generating`을 모두 `false`로 초기화해 중단된 요청 때문에 로딩 플래그가 고착되지 않게 한다. `loadTrajectory`는 `selectedAuthorId`를 직접 쓰지 않아 `selectAuthor` → effect 단방향 흐름(이중 fetch 방지)을 유지한다.
- **실패 / 예외 정책:** `fetchAuthorTrajectoryOptional`이 `null`(`204`)을 반환하면 오류 대신 `notYetGenerated = true`로 전환한다. `ApiError`(422, 409, 502, 503 등)는 `problem.detail || problem.title`을 노출한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** CustomHook (다단계 비동기 오케스트레이션)
- **선택 이유:** 저자 목록 조회와 궤적 조회/생성 Abort 경계를 분리해 빠른 논문 전환·저자 클릭 중 발생하는 race condition을 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-LNS-API-002`, `CL-LNS-MDL-002`, `CL-SHR-API-001`을 호출하며 `CL-LNS-CMP-004`가 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `selectNonce`는 동일 저자 ID를 수동 재조회할 때도 effect를 1회만 트리거하는 키이므로 제거하지 않는다. `runGenerate` 시작 시 `loadingTrajectory`를 `false`로 초기화해 상태 충돌을 방지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-404`, Stage 4 v2.3; Abort 시 로딩 플래그 초기화 및 단방향 상태 흐름 보강)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-HOK-003`
- **소스 파일:** [`frontend/src/features/lens/hooks/useAuthorTrajectory.ts`](../../../../frontend/src/features/lens/hooks/useAuthorTrajectory.ts) (`170줄`, `ts`)
- **Bounded Context / Layer:** `lens` / `hooks`
- **요구사항:** `FR-404`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-API-002`](CL-LNS-API-002.md) — Diff Lens 비교·종합 및 저자 목록·관점 진화 궤적 REST API 클라이언트 (`lens/api`, `code_import`)
- [`CL-LNS-MDL-002`](CL-LNS-MDL-002.md) — Diff Lens 5축 비교 매트릭스·종합 및 저자 관점 진화 궤적 OpenAPI 1:1 타입 정의 (`lens/model`, `code_import`)
- [`CL-SHR-API-001`](../shared/CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-CMP-004`](CL-LNS-CMP-004.md) — 저자 관점 진화 궤적(AUTHOR_TRAJECTORY) 저자 선택·연대기 타임라인·검증 근거 패널 (`lens/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
