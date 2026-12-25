---
id: CL-ING-AOU-012
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/cache/RedisDailyBudgetGuardAdapter.java
reqs: [FR-501, NFR-03, NFR-05]
pattern: RedisLuaBudgetGuard
---

# CL-ING-AOU-012 — RedisDailyBudgetGuardAdapter

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `citelens:budget:{source}:{yyyyMMdd}` 키에 대해 Redis Lua 스크립트로 `current + cost > hardCap` 검사, `INCRBY`, `EXPIRE(48h)`를 원자 처리한다. Redis 장애 시 합성된 `DailyBudgetTracker`로 자동 폴백한다.
- **비책임 (Does NOT Own):** 외부 HTTP 호출 및 예산 임계값 설정 로딩(`IngestionConfig`)은 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `consume(String sourceKey, long costMicroUsd)`, `currentSpentMicroUsd(String sourceKey)`
- **불변식 (Invariants):**
  - 하드캡 초과 시 Lua가 증가 없이 `-1`을 반환하며, Redis 예외 `try/catch` 바깥에서 `DomainException(EXTERNAL_BUDGET_EXCEEDED)`를 던져 초과 예외가 폴백으로 삼켜지지 않도록 한다.
  - `(updated - cost) < warn && updated >= warn` 교차 순간에만 `true`를 반환해 다중 레플리카에서도 1회 경고한다.
- **실패 / 예외 정책:** Redis 연결 예외 또는 `null` 반환 시에만 로컬 `DailyBudgetTracker`로 강등한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** RedisLuaBudgetGuard + Composition Fallback
- **선택 이유:** `ADR-004`·SRS §5.5의 분산 예산 하드캡 계약을 재시작·다중 레플리카 환경에서 원자적으로 보장하면서 장애 시 기존 도메인 추적기를 합성해 재사용한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `ExternalBudgetGuardPort` 구현체로 `OpenAlexBatchAdapter`에 주입되며, `DailyBudgetTracker`를 임계값 공급원 및 폴백으로 합성한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `updated < 0L` 예외 throw를 절대 Redis `try/catch` 블록 안으로 옮기지 않는다.
- 키 날짜 포맷은 주입된 UTC `Clock`과 `BASIC_ISO_DATE`(`yyyyMMdd`)를 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-26`: `ADR-004` Redis Lua 원자적 예산 가드 구현 및 폴백 합성 신설 (`FR-501`, `NFR-03`, `NFR-05`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-012`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/cache/RedisDailyBudgetGuardAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/cache/RedisDailyBudgetGuardAdapter.java) (`127줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-501`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-DOM-002`](CL-ING-DOM-002.md) — OpenAlex 일일 크레딧 예산(마이크로달러) 원자적 추적 및 하드캡 차단기 (`ingestion/domain`, `code_import`)
- [`CL-ING-POU-005`](CL-ING-POU-005.md) — 외부 학술 API 일일 크레딧 예산(마이크로달러) 분산 원자 차감·하드캡 차단 포트 (`ingestion/port-out`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
<!-- AUTO-INDEX:END -->
