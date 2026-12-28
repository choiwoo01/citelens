---
id: CL-SHR-CMP-002
feature: shared
layer: components
file: frontend/src/shared/components/ResearchNotebookPanel.tsx
reqs: [FR-101, FR-201, FR-301, FR-401]
pattern: PresentationalComponent
---

# CL-SHR-CMP-002 — ResearchNotebookPanel

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 열람/스크랩 논문 목록 탭, 인라인 메모 편집, 필터 맥락 배지, 단건/일괄 Markdown·BibTeX 클립보드 복사 및 `.md`/`.csv`/`.json` 파일 다운로드를 제공한다.
- **비책임 (Does NOT Own):** 데이터 영속성(`localStorage`)과 직렬화 포맷 규칙은 `useResearchNotebook`과 `researchNotebookExport`에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 타입:** `ResearchNotebookPanelProps`, `ResearchNotebookPanel`
- **불변식 (Invariants):** 빈 목록에서는 복사/다운로드 버튼을 비활성화하며, 클립보드 API 실패 시 `execCommand('copy')` 폴백 후 사용자 안내 메시지를 표시한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Presentational Component
- **선택 이유:** 상태 소유권과 직렬화 책임을 분리해 UI 재사용성과 테스트 용이성을 높인다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `App.tsx`(`CL-SHR-CMP-001`)에서 `useResearchNotebook` 상태를 주입받고 `researchNotebookExport`(`CL-SHR-MDL-003`)를 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `components/` 계층 내 `fetch`/`axios` 직접 호출 금지, 파일 220줄 상한 준수.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (연구 노트 복사·다운로드 UI)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-CMP-002`
- **소스 파일:** [`frontend/src/shared/components/ResearchNotebookPanel.tsx`](../../../../frontend/src/shared/components/ResearchNotebookPanel.tsx) (`201줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `components`
- **요구사항:** `FR-101`, `FR-201`, `FR-301`, `FR-401`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-MDL-002`](CL-SHR-MDL-002.md) — 연구 노트 기록(필터 맥락·5축 관점·읽기 순서·메모·스크랩) 순수 타입 및 불변 병합기 (`shared/model`, `code_import`)
- [`CL-SHR-MDL-003`](CL-SHR-MDL-003.md) — 연구 노트 Markdown·BibTeX·CSV(UTF-8 BOM)·JSON 순수 직렬화 내보내기 유틸 (`shared/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
