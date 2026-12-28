---
id: CL-SHR-AIN-001
feature: shared
layer: adapter-in
file: backend/src/main/java/com/citelens/shared/adapter/in/web/GlobalProblemExceptionHandler.java
reqs: [INFRA, NFR-05]
pattern: ProblemDetailAdvice
---

# CL-SHR-AIN-001 — `GlobalProblemExceptionHandler`

## 1. 책임과 비책임 경계
- **책임:** `DomainException`, `IllegalArgumentException`, 미처리 예외를 RFC 7807 `ProblemDetail` (`type`, `title`, `status`, `detail`, `errorCode`, `traceId`)로 통일 변환한다.
- **비책임:** 도메인 예외 생성 규칙 및 로깅 파이프라인 구성.

## 2. 공개 계약 및 불변식
- 모든 미처리 `Exception`은 내부 스택/민감 정보를 숨기고 `INTERNAL_ERROR` + `"Unexpected server error"`로 응답한다.
- OpenTelemetry `Tracer` 미구성 시 `traceId`는 `"none"`으로 안전 폴백한다.

## 3. 적용 OOP 패턴 및 선택 근거
- `ObjectProvider<Tracer>` 생성자 주입으로 필드 `@Autowired` 없이 선택적 관측성 의존성을 안전하게 처리한다.

## 4. 연관 컴포넌트 상호작용
- `CL-SHR-DOM-002`(`ErrorCode`), `CL-SHR-DOM-003`(`DomainException`)을 참조하며 프론트엔드 `CL-SHR-MDL-001`(`ProblemDetail`)과 계약을 공유한다.

## 5. 수정 시 에이전트 주의사항
- `@Transactional` 금지(`adapter-in`). 응답 필드명 변경 시 `docs/api/openapi.yaml`의 `ProblemDetail`과 동기화한다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성
- `2026-12-28`: CP1 감사 수정 (`F-10`) — `MethodArgumentTypeMismatchException`을 `400 INVALID_REQUEST`로 변환
- `2026-12-28`: CP1 재감사 수정 (`F-24`) — `ResponseEntityExceptionHandler` 확장 및 `handleTypeMismatch` 오버라이드로 Spring MVC 4xx(404/405/400) 보존

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-AIN-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/adapter/in/web/GlobalProblemExceptionHandler.java`](../../../../backend/src/main/java/com/citelens/shared/adapter/in/web/GlobalProblemExceptionHandler.java) (`83줄`, `java`)
- **Bounded Context / Layer:** `shared` / `adapter-in`
- **요구사항:** `INFRA`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-002`](CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
