---
id: CL-SHR-MDL-001
feature: shared
layer: model
file: frontend/src/shared/model/problemDetail.ts
reqs: [SHARED, NFR-06]
pattern: Model
---

# CL-SHR-MDL-001 — `problemDetail.ts`

## 1. 책임과 비책임 경계
- **책임:** RFC 7807 `ProblemDetail` 및 `SystemMeta` 공용 불변 TypeScript 인터페이스 정의.
- **비책임:** HTTP 요청 및 상태 관리(`CL-SHR-API-001`, `CL-SHR-HOK-001` 담당).

## 2. 공개 계약 및 불변식
- `ProblemDetail`: `type`, `title`, `status`, `detail`, `errorCode`, `traceId`
- `SystemMeta`: `service`, `llmProvider`, `filterModel`, `lensModel`, `lensSchemaVersion`, `lensPromptVersion`, `filterPromptVersion`, `timestamp`

## 3. 적용 OOP 패턴 및 선택 근거
- `readonly` 속성 및 `any` 배제로 백엔드 DTO(`CL-SHR-AIN-003`)와의 계약 드리프트를 컴파일타임에 차단한다.

## 4. 연관 컴포넌트 상호작용
- `CL-SHR-API-001`, `CL-SHR-HOK-001`이 참조한다.

## 5. 수정 시 에이전트 주의사항
- `model/` 계층에서 `api/`, `hooks/`, `components/` import 금지.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-MDL-001`
- **소스 파일:** [`frontend/src/shared/model/problemDetail.ts`](../../../../frontend/src/shared/model/problemDetail.ts) (`29줄`, `ts`)
- **Bounded Context / Layer:** `shared` / `model`
- **요구사항:** `NFR-06`, `SHARED`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-API-001`](CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`)
- [`CL-SHR-CMP-003`](CL-SHR-CMP-003.md) — CiteLens v2.2 상단 브랜드 헤더 및 백엔드 런타임 메타 상태 카드 (`shared/components`)
- [`CL-SHR-HOK-001`](CL-SHR-HOK-001.md) — 시스템 메타 정보 조회 상태(loading/data/error) 관리 React 훅 (`shared/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
