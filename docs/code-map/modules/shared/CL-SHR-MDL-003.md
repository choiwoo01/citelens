---
id: CL-SHR-MDL-003
feature: shared
layer: model
file: frontend/src/shared/model/researchNotebookExport.ts
reqs: [FR-101, FR-201, FR-301, FR-401]
pattern: PureFormatter
---

# CL-SHR-MDL-003 — researchNotebookExport

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `RecordedPaperNote` 목록 또는 단건을 Markdown, BibTeX, CSV(UTF-8 BOM, RFC 4180 이스케이프), JSON 문자열로 변환한다.
- **비책임 (Does NOT Own):** 브라우저 클립보드 API 호출이나 파일 다운로드 트리거는 UI 계층(`ResearchNotebookPanel`)에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 함수:** `formatSingleNoteAsMarkdown`, `formatNotesAsMarkdown`, `formatSingleNoteAsBibtex`, `formatNotesAsBibtex`, `formatNotesAsCsv`, `formatNotesAsJson`
- **불변식 (Invariants):** CSV는 항상 `\uFEFF` UTF-8 BOM으로 시작해 Excel 한글 깨짐을 방지하며, BibTeX 키는 영숫자+연도+paperId 조합으로 안전하게 생성한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Pure Formatter Module
- **선택 이유:** 4가지 출력 포맷을 DOM 비의존 순수 함수로 분리해 회귀 테스트와 추후 포맷 확장을 안전하게 한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `researchNotebook.ts`(`CL-SHR-MDL-002`) 타입에 의존하고, `ResearchNotebookPanel`(`CL-SHR-CMP-002`) 및 `App`(`CL-SHR-CMP-001`)에서 호출된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- CSV 셀에 쉼표/줄바꿈/큰따옴표가 포함될 때 `escapeCsvCell`을 반드시 거쳐야 한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (Markdown/BibTeX/CSV/JSON 내보내기 포맷터)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-MDL-003`
- **소스 파일:** [`frontend/src/shared/model/researchNotebookExport.ts`](../../../../frontend/src/shared/model/researchNotebookExport.ts) (`140줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `model`
- **요구사항:** `FR-101`, `FR-201`, `FR-301`, `FR-401`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-MDL-002`](CL-SHR-MDL-002.md) — 연구 노트 기록(필터 맥락·5축 관점·읽기 순서·메모·스크랩) 순수 타입 및 불변 병합기 (`shared/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)
- [`CL-SHR-CMP-002`](CL-SHR-CMP-002.md) — 열람/스크랩 연구 노트 패널(필터 맥락·메모·Markdown/BibTeX 복사·MD/CSV/JSON 다운로드) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/shared/model/researchNotebookExport.test.ts`](../../../../frontend/src/shared/model/researchNotebookExport.test.ts)
<!-- AUTO-INDEX:END -->
