---
id: CL-SHR-HOK-002
feature: shared
layer: hooks
file: frontend/src/shared/hooks/useResearchNotebook.ts
reqs: [FR-101, FR-201, FR-301, FR-401]
pattern: DataHook
---

# CL-SHR-HOK-002 — useResearchNotebook

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `localStorage`(`citelens.researchNotebook.v1`)를 백엔드로 삼아 열람 기록, 필터 맥락, 5축 관점, 읽기 순서, ★ 스크랩, 한 줄 메모 상태를 영속 관리한다.
- **비책임 (Does NOT Own):** 포맷 문자열 생성과 클립보드/파일 다운로드는 `researchNotebookExport` 및 `ResearchNotebookPanel`에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `recordPaperView`, `recordTreeNodeView`, `attachLens`, `attachTree`, `toggleBookmark`, `toggleBookmarkPaper`, `toggleBookmarkNode`, `updateMemo`, `removeNote`, `clearUnbookmarked`, `clearAll`
- **불변식 (Invariants):** `localStorage`가 비활성·용량 초과여도 예외를 삼키고 인메모리 상태를 정상 유지한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Stateful Data Hook wrapping pure reducers (`researchNotebook.ts`)
- **선택 이유:** 영속 계층(Storage)과 병합 규칙(Model)을 분리해 서버 DB 스키마 추가 없이도 사용자 탐색 세션을 안전하게 보존한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `App.tsx`(`CL-SHR-CMP-001`)에서 단일 인스턴스로 조립해 검색·관점·트리·노트 패널에 콜백을 연결한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `localStorage` 스키마 변경 시 `STORAGE_KEY` 버전을 올려 기존 브라우저 데이터가 파싱 오류를 일으키지 않게 한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (로컬 연구 노트 영속 훅)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-HOK-002`
- **소스 파일:** [`frontend/src/shared/hooks/useResearchNotebook.ts`](../../../../frontend/src/shared/hooks/useResearchNotebook.ts) (`148줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `hooks`
- **요구사항:** `FR-101`, `FR-201`, `FR-301`, `FR-401`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-MDL-001`](../lens/CL-LNS-MDL-001.md) — 저자 관점 5축, 원문 문장 근거 검증(Evidence Jump 문맥·OA URL 포함), 작업 상태 타입 (`lens/model`, `code_import`)
- [`CL-PPR-MDL-001`](../paper/CL-PPR-MDL-001.md) — 논문 검색·요약 응답, 분야 프로파일, 동료심사 신뢰 등급 도메인 타입 정의 (`paper/model`, `code_import`)
- [`CL-SHR-MDL-002`](CL-SHR-MDL-002.md) — 연구 노트 기록(필터 맥락·5축 관점·읽기 순서·메모·스크랩) 순수 타입 및 불변 병합기 (`shared/model`, `code_import`)
- [`CL-TRE-MDL-001`](../dependencytree/CL-TRE-MDL-001.md) — 의존성 트리 DAG·인용 문맥/입장·주경로·연관 논문·철회 폭발 반경 타입 정의 (`dependencytree/model`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
