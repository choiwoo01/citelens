---
id: CL-ING-DOM-002
feature: ingestion
layer: domain
file: backend/src/main/java/com/citelens/ingestion/domain/DailyBudgetTracker.java
reqs: [FR-501, NFR-03]
pattern: DomainGuard
---

# CL-ING-DOM-002 — `DailyBudgetTracker`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** OpenAlex 일일 크레딧 예산(마이크로달러) 임계값 보유 및 Redis 장애 시 폴백용 로컬 원자적 추적기·하드캡 차단기.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/ingestion/domain/DailyBudgetTracker.java`
- **패턴 / 계층:** `DomainGuard` (`ingestion` / `domain`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지. `warnMicroUsd()`/`hardCapMicroUsd()`로 임계값을 단일 진실 공급원으로 제공한다. 주 저장소는 `RedisDailyBudgetGuardAdapter`(`CL-ING-AOU-012`)이며 본 클래스는 폴백 합성에 사용된다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `DomainGuard` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-ING-DOM-002`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-26`: `RedisDailyBudgetGuardAdapter` 폴백 합성용 `warnMicroUsd()`/`hardCapMicroUsd()` 접근자 추가 (`FR-501`, `NFR-03`)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-501, NFR-03`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-DOM-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/domain/DailyBudgetTracker.java`](../../../../backend/src/main/java/com/citelens/ingestion/domain/DailyBudgetTracker.java) (`84줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `domain`
- **요구사항:** `FR-501`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-012`](CL-ING-AOU-012.md) — Redis Lua 원자적 일일 예산 가드(citelens:budget:{source}:{yyyyMMdd}, 장애 시 로컬 DailyBudgetTracker 폴백) (`ingestion/adapter-out`)
- [`CL-ING-CFG-001`](CL-ING-CFG-001.md) — 학술 API RestClient, 공유 S2 CircuitBreaker/Bulkhead, 일일 예산 추적기 및 seed-60-papers.json 빈 등록 (`ingestion/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/domain/DailyBudgetTrackerUnitTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/domain/DailyBudgetTrackerUnitTest.java)
<!-- AUTO-INDEX:END -->
