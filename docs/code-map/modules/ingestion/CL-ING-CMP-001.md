---
id: CL-ING-CMP-001
feature: ingestion
layer: components
file: frontend/src/features/ingestion/components/PaperImportBar.tsx
reqs: [FR-103, NFR-09]
pattern: PresentationalComponent
---

# CL-ING-CMP-001 — 실시간 논문 유입 입력 바 및 SSRF 차단 배너

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** DOI/arXiv ID/OpenAlex ID/허용 HTTPS URL 입력 폼, 임베딩 즉시 생성 체크박스, `SSRF_BLOCKED` 보안 차단 알림, 201/200 유입 결과 배너 및 `선택하여 보기` 버튼을 렌더링한다.
- **비책임 (Does NOT Own):** HTTP 호출, URL 화이트리스트 실제 보안 집행(백엔드 `SsrfUrlPolicy` 책임), 전역 선택 논문 상태 저장은 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `PaperImportBar({ onSelectPaper })`.
- **불변식 (Invariants):** 접근성 라벨(`.cl-sr-only` + `htmlFor`), `role="alert"`(오류), `role="status"`(유입 결과)를 제공한다. `importResult` 지역 변수로 좁혀 non-null assertion 없이 안전하게 참조한다.
- **실패 / 예외 정책:** `errorCode === 'SSRF_BLOCKED'`인 경우 `[보안 정책 차단]` 접두를 붙여 일반 네트워크 오류와 구분한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** PresentationalComponent (상태 위임형 뷰)
- **선택 이유:** 비동기·취소 로직을 `CL-ING-HOK-001`로 위임해 JSX를 100줄 이하로 유지하고 `components/` 내 `fetch` 금지를 준수한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-ING-HOK-001`을 소비하고 `CL-SHR-CMP-001`(`App.tsx`)에서 `setSelectedPaperId`를 `onSelectPaper`로 연결한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 입력 폼에 `fetch`를 직접 추가하지 말고 `usePaperImport`를 확장한다. 201/200 상태 배지 색상은 WCAG AA 대비를 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-103`, `NFR-09`, Stage 4 v2.3)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-CMP-001`
- **소스 파일:** [`frontend/src/features/ingestion/components/PaperImportBar.tsx`](../../../../frontend/src/features/ingestion/components/PaperImportBar.tsx) (`100줄`, `ts`)
- **Bounded Context / Layer:** `ingestion` / `components`
- **요구사항:** `FR-103`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-HOK-001`](CL-ING-HOK-001.md) — 실시간 논문 Import 상태·AbortController·SSRF 오류 안내 관리 훅 (`ingestion/hooks`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-CMP-001`](../shared/CL-SHR-CMP-001.md) — CiteLens v2.3 통합 워크벤치 셸(헤더 + Import + 프리셋 + 검색/관점 + Diff/저자궤적 + 트리 + 노트 + 푸터) (`shared/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`frontend/src/features/ingestion/components/PaperImportBar.test.tsx`](../../../../frontend/src/features/ingestion/components/PaperImportBar.test.tsx)
<!-- AUTO-INDEX:END -->
