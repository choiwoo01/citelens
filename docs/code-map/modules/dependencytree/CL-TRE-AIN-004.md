---
id: CL-TRE-AIN-004
feature: dependencytree
layer: adapter-in
file: backend/src/main/java/com/citelens/dependencytree/adapter/in/web/RelatedWorksController.java
reqs: [FR-304]
pattern: RestController
---

# CL-TRE-AIN-004 — RelatedWorksController

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `GET /api/v1/papers/{paperId}/related-works` HTTP 진입점 및 DTO 반환.
- **비책임 (Does NOT Own):** 트랜잭션 및 DB/Redis 접근.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 쿼리 파라미터 `limit` 기본값 `15`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 얇은 Controller(`port-in`만 의존).

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `GetRelatedWorksUseCase`를 호출하고 `RelatedWorksResponseDto`를 반환한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `@Transactional`을 붙이지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AIN-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/in/web/RelatedWorksController.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/in/web/RelatedWorksController.java) (`38줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-in`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-AIN-003`](CL-TRE-AIN-003.md) — RelatedWorksResponse OpenAPI 1:1 매핑 응답 DTO (`dependencytree/adapter-in`, `declared`)
- [`CL-TRE-PIN-002`](CL-TRE-PIN-002.md) — Co-citation 및 Bibliographic Coupling 연관 논문 조회 유스케이스 포트 (`dependencytree/port-in`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-TRE-API-001`](CL-TRE-API-001.md) — 공유 엔드포인트 `GET /api/v1/papers/{param}/related-works` (`dependencytree/api`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
