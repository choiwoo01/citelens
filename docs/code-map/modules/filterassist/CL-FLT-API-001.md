---
id: CL-FLT-API-001
feature: filterassist
layer: api
file: frontend/src/features/filterassist/api/filterAssistApi.ts
reqs: [FR-201, FR-202, FR-203]
pattern: ApiClient
---

# CL-FLT-API-001 — `filterAssistApi.ts`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/filter-assist/preview` 호출을 캡슐화한다.
- **비책임 (Does NOT Own):** React 상태 관리 및 UI 렌더링.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `previewFilterPresets(request, signal?)`
- **불변식 (Invariants):** RFC 7807 오류는 `httpClient.apiPostJson`이 `ApiError`로 변환한다.
- **실패 / 예외 정책:** 네트워크/HTTP 오류 시 `ApiError` reject.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ApiClient
- **선택 이유:** 컴포넌트에서 `fetch`를 격리하고 백엔드 엔드포인트와 자동 크로스스택 링크를 연결한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-SHR-API-001` 및 `CL-FLT-MDL-001`을 사용해 `CL-FLT-AIN-002`와 통신한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `components/`나 `hooks/`를 import하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `FR-203`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-API-001`
- **소스 파일:** [`frontend/src/features/filterassist/api/filterAssistApi.ts`](../../../../frontend/src/features/filterassist/api/filterAssistApi.ts) (`23줄`, `ts`)
- **Bounded Context / Layer:** `filterassist` / `api`
- **요구사항:** `FR-201`, `FR-202`, `FR-203`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-MDL-001`](CL-FLT-MDL-001.md) — 자연어 필터 추천 3종 프리셋·Dry-Run·자동 완화 이력 타입 정의 (`filterassist/model`, `code_import`)
- [`CL-SHR-API-001`](../shared/CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-HOK-001`](CL-FLT-HOK-001.md) — 자연어 필터 추천 입력·실행·오류 상태 관리 React 훅 (`filterassist/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AIN-002`](CL-FLT-AIN-002.md) — 공유 엔드포인트 `POST /api/v1/filter-assist/preview` (`filterassist/adapter-in`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
