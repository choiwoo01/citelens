---
id: CL-FLT-CMP-001
feature: filterassist
layer: components
file: frontend/src/features/filterassist/components/FilterAssistPanel.tsx
reqs: [FR-201, FR-202, FR-203]
pattern: PresentationalComponent
---

# CL-FLT-CMP-001 — `FilterAssistPanel.tsx`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 자연어 질문 입력 폼, `degradedMode` 안내 배너, 3종 프리셋 카드(예상 건수·캐시 히트·제외 프리프린트/철회 건수·연도 분포·자동 완화 배지·클릭 가능한 샘플 논문 2편) 렌더링.
- **비책임 (Does NOT Own):** 직접 HTTP 호출 및 비즈니스 상태 계산.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `FilterAssistPanel({ onSelectPaper })`
- **불변식 (Invariants):** 샘플 논문 클릭 시 `onSelectPaper(paper.paperId)`를 호출한다.
- **실패 / 예외 정책:** 오류 시 `role="alert"` 메시지 표시.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** PresentationalComponent
- **선택 이유:** 훅 분리로 UI 단위 테스트와 변경 영향 추적을 단순화한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-FLT-HOK-001`을 소비하고 `App.tsx`(`CL-SHR-CMP-001`)가 마운트한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 직접 `fetch`/`axios` 금지, `220줄` 상한 유지.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `FR-203`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-CMP-001`
- **소스 파일:** [`frontend/src/features/filterassist/components/FilterAssistPanel.tsx`](../../../../frontend/src/features/filterassist/components/FilterAssistPanel.tsx) (`175줄`, `ts`)
- **Bounded Context / Layer:** `filterassist` / `components`
- **요구사항:** `FR-201`, `FR-202`, `FR-203`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-HOK-001`](CL-FLT-HOK-001.md) — 자연어 필터 추천 입력·실행·오류 상태 관리 React 훅 (`filterassist/hooks`, `code_import`)
- [`CL-FLT-MDL-001`](CL-FLT-MDL-001.md) — 자연어 필터 추천 3종 프리셋·Dry-Run·자동 완화 이력 타입 정의 (`filterassist/model`, `code_import`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](../shared/CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/filterassist/components/FilterAssistPanel.test.tsx`](../../../../frontend/src/features/filterassist/components/FilterAssistPanel.test.tsx)
<!-- AUTO-INDEX:END -->
