---
id: CL-PPR-CMP-002
feature: paper
layer: components
file: frontend/src/features/paper/components/PaperSearchFilters.tsx
reqs: [FR-101, FR-201]
pattern: PresentationalComponent
---

# CL-PPR-CMP-002 — PaperSearchFilters

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `FR-101` 고급 검색 필터 폼(분야 프로파일·키워드·문서 유형·학회 등급·연도·최소 인용·정렬·동료심사·코드·하이브리드)과 적용된 프리셋 요약 배지 바를 렌더링한다.
- **비책임 (Does NOT Own):** API 요청, 프리셋 동기화 상태, 결과 목록·Keyset 버튼 렌더링은 `usePaperSearch` 및 `PaperSearchPanel`에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 타입:** `PaperSearchFiltersProps`, `PaperSearchFilters`
- **불변식 (Invariants):** 다중 `venueTiers`가 프리셋으로 적용되어도 단일 드롭다운은 값을 유실하지 않고 `(다중 N)` 안내로 표시한다.
- **실패 / 예외 정책:** 빈 문자열은 미지정 필터로 전달된다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Presentational Sub-component
- **선택 이유:** `PaperSearchPanel.tsx`가 220줄 상한을 넘지 않도록 필터 입력 책임을 원자적으로 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PaperSearchPanel`(`CL-PPR-CMP-001`) 내부에서 렌더링되며 `paperTypes`(`CL-PPR-MDL-001`) 타입만 의존한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 신규 필터 컨트롤 추가 시 `aria-label`을 명시하고 `usePaperSearch` 및 `paperApi` 직렬화를 함께 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (`FR-101`, `FR-201` 프리셋 적용 UI 분리)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-CMP-002`
- **소스 파일:** [`frontend/src/features/paper/components/PaperSearchFilters.tsx`](../../../../frontend/src/features/paper/components/PaperSearchFilters.tsx) (`156줄`, `ts`)
- **Bounded Context / Layer:** `paper` / `components`
- **요구사항:** `FR-101`, `FR-201`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-MDL-001`](CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-CMP-001`](CL-PPR-CMP-001.md) — 분야 프로파일·동료심사 기본 ON 필터바·신뢰 등급 배지·스크랩 목록 UI 패널 (`paper/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
