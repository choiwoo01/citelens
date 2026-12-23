---
id: CL-SHR-DOM-002
feature: shared
layer: domain
file: backend/src/main/java/com/citelens/shared/domain/ErrorCode.java
reqs: [SHARED]
pattern: ErrorCatalog
---

# CL-SHR-DOM-002 — `ErrorCode`

## 1. 책임과 비책임 경계
- **책임:** 도메인/애플리케이션 전반의 표준 오류 코드·기본 제목·HTTP 상태 정수 매핑을 단일 열거형으로 관리한다.
- **비책임:** Spring `ProblemDetail` 직렬화(`CL-SHR-AIN-001` 담당).

## 2. 공개 계약 및 불변식
- `httpStatus()`(순수 `int`), `code()`, `defaultTitle()` 제공.

## 3. 적용 OOP 패턴 및 선택 근거
- Spring `HttpStatus`를 import하지 않아 `domain` 계층 순수 Java 21 제약을 100% 유지한다.

## 4. 연관 컴포넌트 상호작용
- `CL-SHR-DOM-003`(`DomainException`) 및 `CL-SHR-AIN-001`(`GlobalProblemExceptionHandler`)이 참조한다.

## 5. 수정 시 에이전트 주의사항
- 새 오류 코드 추가 시 `docs/api/openapi.yaml`의 `ProblemDetail.errorCode` 계약과 일관되게 관리한다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-DOM-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/domain/ErrorCode.java`](../../../../backend/src/main/java/com/citelens/shared/domain/ErrorCode.java) (`41줄`, `java`)
- **Bounded Context / Layer:** `shared` / `domain`
- **요구사항:** `SHARED`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-SHR-AIN-001`](CL-SHR-AIN-001.md) — RFC 7807 ProblemDetail 전역 예외 응답 변환기 (`shared/adapter-in`)
- [`CL-SHR-DOM-003`](CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/shared/adapter/in/web/SystemMetaAndErrorIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/shared/adapter/in/web/SystemMetaAndErrorIntegrationTest.java)
- [`backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java`](../../../../backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java)
<!-- AUTO-INDEX:END -->
