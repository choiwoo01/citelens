---
id: CL-PPR-AIN-004
feature: paper
layer: adapter-in
file: backend/src/main/java/com/citelens/paper/adapter/in/web/MaterializedViewAdminController.java
reqs: [FR-101, NFR-08]
pattern: RestController
---

# CL-PPR-AIN-004 — `MaterializedViewAdminController`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/admin/views/refresh` 엔드포인트 매핑 및 `manualTriggerEnabled` 운영 토글 검증.
- **비책임 (Does NOT Own):** 리프레시 SQL·advisory lock·Spring Security RBAC(`Stage 6` `AdminSecurityConfig`에서 일괄 보호).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 성공 `200 OK`, 토글 비활성 `403 Forbidden`, 락 경합 `409 Conflict` (RFC 7807 `ProblemDetail`).

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 얇은 Controller 계층으로 `CL-PPR-PIN-003` 인바운드 포트에만 의존한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-PIN-003`(`RefreshMaterializedViewsUseCase`)을 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `Stage 6` `AdminSecurityConfig` 도입 시 `/api/v1/admin/**` 경로가 자동으로 `X-Admin-Api-Key` RBAC 보호 대상에 포함된다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `v2.1 (Stage 2)` 최초 작성 (`M-02`, `M-08`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-AIN-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/adapter/in/web/MaterializedViewAdminController.java`](../../../../backend/src/main/java/com/citelens/paper/adapter/in/web/MaterializedViewAdminController.java) (`43줄`, `java`)
- **Bounded Context / Layer:** `paper` / `adapter-in`
- **요구사항:** `FR-101`, `NFR-08`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-PIN-003`](CL-PPR-PIN-003.md) — 패싯·인용 허브 Materialized View 동시 리프레시 유스케이스 인바운드 포트 (`paper/port-in`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
