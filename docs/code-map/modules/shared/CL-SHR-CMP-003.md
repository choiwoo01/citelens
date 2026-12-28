---
id: CL-SHR-CMP-003
feature: shared
layer: components
file: frontend/src/shared/components/AppHeader.tsx
reqs: [NFR-06]
pattern: PresentationalComponent
---

# CL-SHR-CMP-003 — `AppHeader`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** CiteLens `v2.2` 상단 브랜드 헤더와 백엔드 런타임 메타(`useSystemMeta` 상태) 카드를 렌더링한다.
- **비책임 (Does NOT Own):** 시스템 메타 HTTP 조회 및 전역 라우팅 상태 관리.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `AppHeader({ data, loading, errorMessage })` — `loading`/`errorMessage`/`data` 상태별로 결정론적 UI를 출력한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `App.tsx` 비대화를 방지하기 위해 헤더 영역을 단일 책임 프레젠테이션 컴포넌트로 분리했다(`M-08`).

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-SHR-MDL-001`(`SystemMeta`) 타입에 의존하며 `CL-SHR-CMP-001`(`App.tsx`)이 마운트한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 직접 `fetch`/`axios` 호출 금지, `220줄` 상한 유지.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: Stage 4 (`v2.3`) 버전 배지 `v2.3` 및 부제 갱신 (`Diff Lens`·`저자 관점 궤적`·`실시간 DOI/arXiv 유입`)
- `2026-12-28`: Stage 3 (`v2.2`) `App.tsx` 분리 과정에서 최초 작성 (`NFR-06`)


<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-CMP-003`
- **소스 파일:** [`frontend/src/shared/components/AppHeader.tsx`](../../../../frontend/src/shared/components/AppHeader.tsx) (`54줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `components`
- **요구사항:** `NFR-06`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-MDL-001`](CL-SHR-MDL-001.md) — RFC 7807 ProblemDetail 및 시스템 메타 공용 타입 정의 (`shared/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
