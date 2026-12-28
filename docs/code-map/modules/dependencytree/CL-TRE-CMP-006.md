---
id: CL-TRE-CMP-006
feature: dependencytree
layer: components
file: frontend/src/features/dependencytree/components/RetractionImpactPanel.tsx
reqs: [FR-304]
pattern: PresentationalComponent
---

# CL-TRE-CMP-006 — `RetractionImpactPanel`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 기준 논문의 하위 1~3홉 인용 영향 반경, 홉별 건수, `METHODOLOGY`/`RESULT` 핵심 의존 수, `truncated` 절삭 안내, 철회 사유 배너를 렌더링한다.
- **비책임 (Does NOT Own):** 직접 HTTP 호출 및 폭발 반경 SQL 집계.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `truncated === true`이면 `role="status"` 상한 절삭 안내를 표시한다. `retractionReason`이 있으면 `role="alert"` 경고 배너를 표시한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 독립 카드로 분리해 홉 변경(`1~3`)이 메인 의존성 트리 렌더링에 영향을 주지 않게 했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-TRE-HOK-004`(`useRetractionImpact`)을 소비하고 `CL-SHR-CMP-001`(`App.tsx`)이 마운트한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 직접 `fetch`/`axios` 금지.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: Stage 3 (`v2.2`) 최초 작성 (`FR-304`)


<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-CMP-006`
- **소스 파일:** [`frontend/src/features/dependencytree/components/RetractionImpactPanel.tsx`](../../../../frontend/src/features/dependencytree/components/RetractionImpactPanel.tsx) (`97줄`, `ts`)
- **Bounded Context / Layer:** `dependencytree` / `components`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-HOK-004`](CL-TRE-HOK-004.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 조회 및 AbortController 정리 훅 (`dependencytree/hooks`, `code_import`)
- [`CL-TRE-MDL-001`](CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](../shared/CL-SHR-CMP-001.md) — CiteLens v2.2 통합 워크벤치 셸(헤더 + 프리셋 + 검색/관점 + 트리/연관/철회반경 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/dependencytree/components/RetractionImpactPanel.test.tsx`](../../../../frontend/src/features/dependencytree/components/RetractionImpactPanel.test.tsx)
<!-- AUTO-INDEX:END -->
