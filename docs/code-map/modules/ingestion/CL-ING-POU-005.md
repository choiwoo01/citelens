---
id: CL-ING-POU-005
feature: ingestion
layer: port-out
file: backend/src/main/java/com/citelens/ingestion/application/port/out/ExternalBudgetGuardPort.java
reqs: [FR-501, NFR-03]
pattern: BudgetGuardPort
---

# CL-ING-POU-005 — ExternalBudgetGuardPort

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 외부 학술 API 일일 크레딧 예산(마이크로달러)의 분산 원자 차감 및 현재 사용량 조회 계약을 정의한다.
- **비책임 (Does NOT Own):** Redis Lua 스크립트 실행 및 로컬 폴백 상태 관리는 `RedisDailyBudgetGuardAdapter`가 소유한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `consume(String sourceKey, long costMicroUsd)`, `currentSpentMicroUsd(String sourceKey)`
- **불변식 (Invariants):** `hardCap` 초과 시 차감 없이 `DomainException(ErrorCode.EXTERNAL_BUDGET_EXCEEDED)`를 발생시킨다. `WARN` 임계 교차 시에만 `true`를 반환한다.
- **실패 / 예외 정책:** Redis 장애 시 어댑터가 로컬 `DailyBudgetTracker`로 폴백하되 예산 초과 예외는 절대 삼키지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** BudgetGuardPort (Hexagonal Outbound Port)
- **선택 이유:** `OpenAlexBatchAdapter`가 구체 저장소(Redis vs 인메모리)에 결합되지 않고 `ADR-004` 분산 예산 제어를 교체·테스트할 수 있도록 한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `OpenAlexBatchAdapter`가 주입받아 호출하고, `RedisDailyBudgetGuardAdapter`가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 다중 인스턴스 배포 환경에서 인메모리 구현체를 주 저장소로 교체하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-26`: `ADR-004` 분산 Redis Lua 예산 가드 정합화 신설 (`FR-501`, `NFR-03`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-POU-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/port/out/ExternalBudgetGuardPort.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/port/out/ExternalBudgetGuardPort.java) (`22줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `port-out`
- **요구사항:** `FR-501`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-002`](CL-ING-AOU-002.md) — OpenAlex 파이프 배치 조회 및 SSRF/크기 상한/중앙 Rate Limit·예산 가드 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-012`](CL-ING-AOU-012.md) — Redis Lua 원자적 일일 예산 가드(citelens:budget:{source}:{yyyyMMdd}, 장애 시 로컬 DailyBudgetTracker 폴백) (`ingestion/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
<!-- AUTO-INDEX:END -->
