---
id: CL-LNS-CMP-004
feature: lens
layer: components
file: frontend/src/features/lens/components/AuthorTrajectoryPanel.tsx
reqs: [FR-404]
pattern: PresentationalComponent
---

# CL-LNS-CMP-004 — 저자 관점 진화 궤적 타임라인 패널

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 선택 논문의 저자 선택 버튼, 수동 OpenAlex Author ID 조회 폼, 미생성(`204`) 생성 액션 카드, `stale`/미검증 제외 배지, 대표 논문 칩, 연대기 관점 변화(`shifts`) 및 원문 근거 인용 목록을 렌더링한다.
- **비책임 (Does NOT Own):** HTTP 호출 및 이중 `AbortController` 취소 처리는 `CL-LNS-HOK-003`에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `AuthorTrajectoryPanel({ paperId, onSelectPaper })`.
- **불변식 (Invariants):** 저자가 없는 논문이 선택된 경우에도 수동 Author ID 입력을 안내하는 빈 상태 메시지를 노출한다. `OMITTED_UNVERIFIED` 변화 항목은 `cl-axis-card-omitted` 및 경고 배지로 시각 구분한다.
- **실패 / 예외 정책:** API 오류(422 논문 부족, 409 경합 등)는 `role="alert"`로 노출한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** PresentationalComponent (상태 위임형 타임라인 뷰)
- **선택 이유:** 비동기 오케스트레이션을 `CL-LNS-HOK-003`으로 완전히 분리해 JSX 가독성과 테스트 결정론을 확보한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-LNS-HOK-003`에 의존하며 `CL-SHR-CMP-001`(`App.tsx`)에서 `selectedPaperId`와 `setSelectedPaperId`를 주입받는다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수동 조회 입력 필드는 `.cl-sr-only` 접근성 라벨을 유지하고, 대표 논문 칩 클릭 시 `onSelectPaper(p.paperId)`로 워크벤치 전체 선택을 동기화한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-404`, Stage 4 v2.3)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-CMP-004`
- **소스 파일:** [`frontend/src/features/lens/components/AuthorTrajectoryPanel.tsx`](../../../../frontend/src/features/lens/components/AuthorTrajectoryPanel.tsx) (`150줄`, `ts`)
- **Bounded Context / Layer:** `lens` / `components`
- **요구사항:** `FR-404`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-HOK-003`](CL-LNS-HOK-003.md) — 논문 소속 저자 조회 및 저자 관점 진화 궤적 조회(204 무소음)·생성 훅 (`lens/hooks`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](../shared/CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/lens/components/AuthorTrajectoryPanel.test.tsx`](../../../../frontend/src/features/lens/components/AuthorTrajectoryPanel.test.tsx)
<!-- AUTO-INDEX:END -->
