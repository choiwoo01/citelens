---
id: CL-ING-API-001
feature: ingestion
layer: api
file: frontend/src/features/ingestion/api/ingestionApi.ts
reqs: [FR-103, NFR-09]
pattern: ApiClient
---

# CL-ING-API-001 — 실시간 논문 Import REST API 클라이언트

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/papers/import` 호출과 `AbortSignal` 전달을 담당한다.
- **비책임 (Does NOT Own):** React 상태 관리, 재시도, 에러 문구 표시, UI 컴포넌트 렌더링은 담당하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `importPaperByIdentifier(request: PaperImportRequest, signal?: AbortSignal): Promise<PaperImportResponse>` (`POST /api/v1/papers/import`).
- **불변식 (Invariants):** 모든 비-2xx 응답은 `CL-SHR-API-001`의 `apiPostJson`을 통해 `ApiError`(RFC 7807 `ProblemDetail`)로 변환된다.
- **실패 / 예외 정책:** `400 INVALID_REQUEST`, `404`, `422 SSRF_BLOCKED`·`EXCLUDED_NOISE`, `502`, `503 EXTERNAL_BUDGET_EXCEEDED`를 `ApiError`로 호출자에게 전파한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ApiClient (Feature 경계 어댑터)
- **선택 이유:** `components/`에서 직접 `fetch`를 호출하지 않도록 차단하고, 백엔드 엔드포인트 계약(`@citelens-endpoints`)을 양방향 인덱스로 추적한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-ING-MDL-001`·`CL-SHR-API-001`에 의존하며, `CL-ING-HOK-001`에서 호출된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `200 OK`(기존 재사용)와 `201 Created`(신규 적재) 모두 `PaperImportResponse.created` 플래그로 구분하므로 HTTP 상태 강제 분기를 넣지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-103`, `NFR-09`, Stage 4 v2.3)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-API-001`
- **소스 파일:** [`frontend/src/features/ingestion/api/ingestionApi.ts`](../../../../frontend/src/features/ingestion/api/ingestionApi.ts) (`23줄`, `ts`)
- **Bounded Context / Layer:** `ingestion` / `api`
- **요구사항:** `FR-103`, `NFR-09`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-MDL-001`](CL-ING-MDL-001.md) — 실시간 DOI/arXiv/OpenAlex 논문 Import 요청·응답 타입 정의 (`ingestion/model`, `code_import`)
- [`CL-SHR-API-001`](../shared/CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-HOK-001`](CL-ING-HOK-001.md) — 실시간 논문 Import 상태·AbortController·SSRF 오류 안내 관리 훅 (`ingestion/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-ING-AIN-005`](CL-ING-AIN-005.md) — 공유 엔드포인트 `POST /api/v1/papers/import` (`ingestion/adapter-in`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
