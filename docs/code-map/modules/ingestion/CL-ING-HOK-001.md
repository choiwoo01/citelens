---
id: CL-ING-HOK-001
feature: ingestion
layer: hooks
file: frontend/src/features/ingestion/hooks/usePaperImport.ts
reqs: [FR-103, NFR-09]
pattern: CustomHook
---

# CL-ING-HOK-001 — 실시간 논문 Import 상태·Abort 관리 훅

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 식별자 입력값, 임베딩 즉시 생성 토글, 로딩·결과·오류 코드/메시지 상태, `AbortController` 취소 수명주기를 관리한다.
- **비책임 (Does NOT Own):** DOM 렌더링과 선택 논문 전역 상태 변경(`onSelectPaper`)은 컴포넌트/상위 셸에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `usePaperImport()` → `{ identifier, setIdentifier, generateEmbedding, setGenerateEmbedding, loading, result, errorMessage, errorCode, submitImport, clearResult }`.
- **불변식 (Invariants):** 공백 입력은 네트워크 호출 전 `INVALID_REQUEST` 오류로 차단하며, 새 요청 시작·언마운트 시 직전 요청을 abort해 오래된 응답으로 상태가 덮이지 않게 한다.
- **실패 / 예외 정책:** `ApiError` 수신 시 `problem.errorCode`와 `problem.detail || problem.title`을 보관하고, 취소된 요청의 오류·완료 콜백은 무시한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** CustomHook (비동기 상태 캡슐화)
- **선택 이유:** `PaperImportBar`를 순수 뷰 컴포넌트로 유지하고, SSRF 차단(`SSRF_BLOCKED`)·취소 레이스 로직을 독립적으로 검증 가능하게 한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-ING-API-001`, `CL-ING-MDL-001`, `CL-SHR-API-001`을 호출하며 `CL-ING-CMP-001`이 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `generateEmbedding` 기본값은 백엔드 계약과 동일하게 `true`로 유지한다. `clearResult` 호출 시 이전 오류 코드도 함께 초기화한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-103`, `NFR-09`, Stage 4 v2.3)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-HOK-001`
- **소스 파일:** [`frontend/src/features/ingestion/hooks/usePaperImport.ts`](../../../../frontend/src/features/ingestion/hooks/usePaperImport.ts) (`84줄`, `ts`)
- **Bounded Context / Layer:** `ingestion` / `hooks`
- **요구사항:** `FR-103`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-API-001`](CL-ING-API-001.md) — 실시간 DOI/arXiv/OpenAlex 논문 Import REST API 클라이언트 (`ingestion/api`, `code_import`)
- [`CL-ING-MDL-001`](CL-ING-MDL-001.md) — 실시간 DOI/arXiv/OpenAlex 논문 Import 요청·응답 타입 정의 (`ingestion/model`, `code_import`)
- [`CL-SHR-API-001`](../shared/CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-CMP-001`](CL-ING-CMP-001.md) — 실시간 DOI/arXiv/OpenAlex 논문 유입 입력 바 및 SSRF 차단·결과 배너 컴포넌트 (`ingestion/components`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
