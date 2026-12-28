---
id: CL-LNS-CMP-003
feature: lens
layer: components
file: frontend/src/features/lens/components/DiffLensPanel.tsx
reqs: [FR-403]
pattern: PresentationalComponent
---

# CL-LNS-CMP-003 — 다중 논문 5축 비교 매트릭스·종합 패널

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 비교 바구니(2~5편) 칩 UI, 0-LLM 5축 매트릭스 테이블, 미분석 논문 Outbox 일괄 큐잉 결과 배너, 합의·상충·연구 공백 종합 카드 및 `cacheHit` 배지를 렌더링한다.
- **비책임 (Does NOT Own):** HTTP 요청, 비교 바구니 상태 영속화, 단일 논문 5축 상세 드로어(`CL-LNS-CMP-001`)는 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `DiffLensPanel({ compareItems, selectedPaperId, onAddCurrentPaper, onRemovePaper, onClear, onSelectPaper })`.
- **불변식 (Invariants):** `paperIds`는 `useMemo`로 메모이즈한다. 2편 미만일 때 비교/종합/큐잉 버튼을 비활성화하며, `OMITTED_UNVERIFIED` 셀은 빨간 배지로 격리하고 검증 셀에 근거 건수를 표시한다.
- **실패 / 예외 정책:** API 오류는 `role="alert"` 배너, 큐잉 결과는 `role="status"` 배너(제외된 논문 ID 포함)로 안내한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** PresentationalComponent (`SynthesisList` 로컬 서브컴포넌트 합성)
- **선택 이유:** 3종 종합 섹션(합의/상충/연구 공백)의 반복 JSX를 내부 헬퍼로 응집해 220줄 이하 상한을 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-LNS-HOK-002`, `CL-LNS-MDL-002`에 의존하고 `CL-SHR-CMP-001`(`App.tsx`)에서 비교 바구니 상태와 연결된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `components/` 내부 직접 `fetch` 금지. 테이블은 `.cl-table-wrap` 스크롤 컨테이너로 모바일/좁은 뷰포트 깨짐을 방지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-403`, Stage 4 v2.3)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-CMP-003`
- **소스 파일:** [`frontend/src/features/lens/components/DiffLensPanel.tsx`](../../../../frontend/src/features/lens/components/DiffLensPanel.tsx) (`210줄`, `ts`)
- **Bounded Context / Layer:** `lens` / `components`
- **요구사항:** `FR-403`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-HOK-002`](CL-LNS-HOK-002.md) — Diff Lens 비교 바구니(2~5편)·0-LLM 매트릭스·종합·Outbox 일괄 큐잉 훅 (`lens/hooks`, `code_import`)
- [`CL-LNS-MDL-002`](CL-LNS-MDL-002.md) — Diff Lens 5축 비교 매트릭스·종합 및 저자 관점 진화 궤적 OpenAPI 1:1 타입 정의 (`lens/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](../shared/CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/lens/components/DiffLensPanel.test.tsx`](../../../../frontend/src/features/lens/components/DiffLensPanel.test.tsx)
<!-- AUTO-INDEX:END -->
