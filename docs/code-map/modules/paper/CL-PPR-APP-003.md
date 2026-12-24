---
id: CL-PPR-APP-003
feature: paper
layer: application
file: backend/src/main/java/com/citelens/paper/application/service/RefreshMaterializedViewsHandler.java
reqs: [FR-101, NFR-08]
pattern: UseCaseHandler
---

# CL-PPR-APP-003 — `RefreshMaterializedViewsHandler`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `Materialized View` 동시 리프레시 실행, `Clock` 기반 소요 시간 측정, 락 경합 시 `ErrorCode.CONFLICT` (`409`) 변환.
- **비책임 (Does NOT Own):** JDBC advisory lock SQL 및 HTTP 토글 검증.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 공개 메서드 1개(`refreshAll()`)만 노출한다.
- `refreshPort`가 `Optional.empty()`를 반환하면 `DomainException(ErrorCode.CONFLICT)`를 던진다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `1 UseCase = 1 Handler Class`, 생성자 주입, `java.time.Clock` 주입 원칙 준수.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-PIN-003`을 구현하고 `CL-PPR-POU-004`를 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 외부 I/O나 장시간 `REFRESH` 구간에 `@Transactional`을 걸지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `v2.1 (Stage 2)` 최초 작성 (`M-02`, `M-08`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-APP-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/service/RefreshMaterializedViewsHandler.java`](../../../../backend/src/main/java/com/citelens/paper/application/service/RefreshMaterializedViewsHandler.java) (`41줄`, `java`)
- **Bounded Context / Layer:** `paper` / `application`
- **요구사항:** `FR-101`, `NFR-08`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-PIN-003`](CL-PPR-PIN-003.md) — 패싯·인용 허브 Materialized View 동시 리프레시 유스케이스 인바운드 포트 (`paper/port-in`, `code_import`)
- [`CL-PPR-POU-004`](CL-PPR-POU-004.md) — advisory lock 기반 Materialized View CONCURRENTLY 리프레시 아웃바운드 포트 (`paper/port-out`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
