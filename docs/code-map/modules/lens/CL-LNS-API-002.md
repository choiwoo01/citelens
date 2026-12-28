---
id: CL-LNS-API-002
feature: lens
layer: api
file: frontend/src/features/lens/api/diffTrajectoryApi.ts
reqs: [FR-403, FR-404]
pattern: ApiClient
---

# CL-LNS-API-002 — Diff Lens 및 저자 관점 궤적 REST API 클라이언트

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/lenses/compare`, `GET /api/v1/papers/{paperId}/authors`, `GET /api/v1/authors/{authorId}/trajectory?allowEmpty=true`, `POST /api/v1/authors/{authorId}/trajectory/jobs` 호출을 캡슐화한다.
- **비책임 (Does NOT Own):** 상태 관리, 에러 UI 표현, 재시도 정책은 훅/컴포넌트에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `comparePaperLenses`, `fetchPaperAuthors`, `fetchAuthorTrajectoryOptional` (`204` → `null`), `generateAuthorTrajectory`.
- **불변식 (Invariants):** `authorId` 경로 변수는 `encodeURIComponent`로 인코딩하며, 모든 호출이 `AbortSignal`을 전달한다. `fetchAuthorTrajectoryOptional`은 `allowEmpty=true`로 미생성 상태를 `204 No Content`(콘솔 404 노이즈 0건)로 처리한다.
- **실패 / 예외 정책:** 비-2xx 응답(409 single-flight 충돌, 422 도메인 정책 거부, 502/503 등)은 `CL-SHR-API-001`의 `ApiError`로 전파된다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ApiClient (Feature HTTP 어댑터)
- **선택 이유:** 4개 신규 엔드포인트 계약을 단일 API 모듈로 집약해 `CL-LNS-API-001`과 책임을 분리하고 양방향 크로스스택 인덱스를 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-LNS-MDL-002`와 `CL-SHR-API-001`에 의존하고 `CL-LNS-HOK-002`, `CL-LNS-HOK-003`이 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `generateAuthorTrajectory`는 동기 `200 OK`를 반환하는 OpenAPI 계약을 따른다. 엔드포인트 경로 변경 시 `@citelens-endpoints` 헤더를 함께 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-403`, `FR-404`, Stage 4 v2.3)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-API-002`
- **소스 파일:** [`frontend/src/features/lens/api/diffTrajectoryApi.ts`](../../../../frontend/src/features/lens/api/diffTrajectoryApi.ts) (`54줄`, `ts`)
- **Bounded Context / Layer:** `lens` / `api`
- **요구사항:** `FR-403`, `FR-404`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-MDL-002`](CL-LNS-MDL-002.md) — Diff Lens 5축 비교 매트릭스·종합 및 저자 관점 진화 궤적 OpenAPI 1:1 타입 정의 (`lens/model`, `code_import`)
- [`CL-SHR-API-001`](../shared/CL-SHR-API-001.md) — RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 (`shared/api`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-HOK-002`](CL-LNS-HOK-002.md) — Diff Lens 비교 바구니(2~5편)·0-LLM 매트릭스·종합·Outbox 일괄 큐잉 훅 (`lens/hooks`)
- [`CL-LNS-HOK-003`](CL-LNS-HOK-003.md) — 논문 소속 저자 조회 및 저자 관점 진화 궤적 조회(204 무소음)·생성 훅 (`lens/hooks`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-LNS-AIN-005`](CL-LNS-AIN-005.md) — 공유 엔드포인트 `POST /api/v1/lenses/compare` (`lens/adapter-in`)
- [`CL-LNS-AIN-007`](CL-LNS-AIN-007.md) — 공유 엔드포인트 `GET /api/v1/authors/{param}/trajectory` (`lens/adapter-in`)
- [`CL-LNS-AIN-007`](CL-LNS-AIN-007.md) — 공유 엔드포인트 `GET /api/v1/papers/{param}/authors` (`lens/adapter-in`)
- [`CL-LNS-AIN-007`](CL-LNS-AIN-007.md) — 공유 엔드포인트 `POST /api/v1/authors/{param}/trajectory/jobs` (`lens/adapter-in`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
