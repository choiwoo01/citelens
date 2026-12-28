---
id: CL-SHR-CMP-004
feature: shared
layer: components
file: frontend/src/shared/components/AppFooter.tsx
reqs: [NFR-06, NFR-07]
pattern: PresentationalComponent
---

# CL-SHR-CMP-004 — `AppFooter`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Semantic Scholar 필수 출처 링크(`https://www.semanticscholar.org/?utm_source=api`)와 다중 학술 DB 출처 고지 푸터를 렌더링한다.
- **비책임 (Does NOT Own):** 외부 API 상태 조회.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 외부 링크는 반드시 `target="_blank" rel="noopener noreferrer"` 및 정확한 `utm_source=api` URL을 유지한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 출처 고지 정책 변경 시 단일 파일만 수정하면 되도록 응집도를 높였다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-SHR-CMP-001`(`App.tsx`) 하단에 고정 마운트된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Semantic Scholar 필수 귀속 링크(`utm_source=api`)를 제거하거나 변조하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: Stage 3 (`v2.2`) 최초 작성 (`NFR-06`, `NFR-07`)


<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-CMP-004`
- **소스 파일:** [`frontend/src/shared/components/AppFooter.tsx`](../../../../frontend/src/shared/components/AppFooter.tsx) (`31줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `components`
- **요구사항:** `NFR-06`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/shared/components/AppFooter.test.tsx`](../../../../frontend/src/shared/components/AppFooter.test.tsx)
<!-- AUTO-INDEX:END -->
