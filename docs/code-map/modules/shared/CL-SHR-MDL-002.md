---
id: CL-SHR-MDL-002
feature: shared
layer: model
file: frontend/src/shared/model/researchNotebook.ts
reqs: [FR-101, FR-201, FR-301, FR-401]
pattern: Model
---

# CL-SHR-MDL-002 — researchNotebook

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 필터 맥락·5축 저자 관점 스냅샷·의존성 읽기 순서·메모·스크랩을 담는 `RecordedPaperNote` 모델과 순수 불변 Upsert/병합 함수를 정의한다.
- **비책임 (Does NOT Own):** `localStorage` 입출력, 클립보드 복사, 파일 다운로드, 내보내기 포맷 직렬화는 `useResearchNotebook` 및 `researchNotebookExport`에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 타입:** `RecordedPaperNote`, `ResearchFilterContext`, `RecordedLensSnapshot`, `RecordedReadingStep`
- **주요 함수:** `describeFilterSnapshot`, `upsertViewedPaper`, `upsertTreeNodeNote`, `attachLensToNotes`, `attachTreeToNotes`
- **불변식 (Invariants):** 모든 병합 함수는 원본 배열·객체를 변이하지 않으며, 동일 `source:label` 필터 맥락은 중복 적재하지 않고 최대 5개만 유지한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Pure Immutable Model & Reducers
- **선택 이유:** 부작용 없는 순수 함수로 분리해 React 없이 단위 테스트를 결정론적으로 실행할 수 있다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `paperTypes`, `lensTypes`, `treeTypes`의 공개 `model` 타입만 참조하며, `useResearchNotebook`과 `researchNotebookExport`가 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `RecordedPaperNote` 필드 추가 시 `localStorage` 키 버전 호환성과 `researchNotebookExport.ts` 직렬화 컬럼을 함께 점검한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (열람 기록·필터 맥락·스크랩 통합 모델)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-MDL-002`
- **소스 파일:** [`frontend/src/shared/model/researchNotebook.ts`](../../../../frontend/src/shared/model/researchNotebook.ts) (`199줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `model`
- **요구사항:** `FR-101`, `FR-201`, `FR-301`, `FR-401`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-MDL-001`](../lens/CL-LNS-MDL-001.md) — 저자 관점 5축, 원문 문장 근거 검증(Evidence Jump 문맥·OA URL 포함), 작업 상태 타입 (`lens/model`, `code_import`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)
- [`CL-TRE-MDL-001`](../dependencytree/CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-002`](CL-SHR-CMP-002.md) — 열람/스크랩 연구 노트 패널(필터 맥락·메모·Markdown/BibTeX 복사·MD/CSV/JSON 다운로드) (`shared/components`)
- [`CL-SHR-HOK-002`](CL-SHR-HOK-002.md) — localStorage 기반 열람 기록·스크랩·메모·관점/트리 자동 병합 상태 관리 훅 (`shared/hooks`)
- [`CL-SHR-MDL-003`](CL-SHR-MDL-003.md) — 연구 노트 Markdown·BibTeX·CSV(UTF-8 BOM)·JSON 순수 직렬화 내보내기 유틸 (`shared/model`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/shared/model/researchNotebookExport.test.ts`](../../../../frontend/src/shared/model/researchNotebookExport.test.ts)
<!-- AUTO-INDEX:END -->
