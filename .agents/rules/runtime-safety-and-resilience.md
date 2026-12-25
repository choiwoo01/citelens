---
trigger: always_on
description: CiteLens PostgreSQL 트랜잭션 중단(25P02) 방지, 비동기 상태 머신 고아 회수, Redis 분산 락/예산 원자성 및 ADR-코드 일치 규칙
---

# CiteLens Runtime Safety, Distributed State & ADR Fidelity Rules

## 1. PostgreSQL 트랜잭션 중단(`25P02`) 방지 규칙
- `@Transactional` 메서드 내부에서 `DataAccessException` / `SQLException`(특히 `statement_timeout` `57014`, 제약 위반 `23505`)을 `catch`한 뒤 **동일 트랜잭션 안에서 후속 SQL(폴백 조회, 에러 로그 기록 등)을 실행하는 것을 금지**한다.
- 타임아웃/오류 시 DB 폴백 쿼리가 필요한 경우 반드시 `TransactionTemplate`으로 본 쿼리 트랜잭션 경계를 분리해 롤백 완료 후 실행하거나, 명시적 `SAVEPOINT` + `ROLLBACK TO SAVEPOINT`를 사용한다.

## 2. 비동기 상태 머신 크래시 창구(Crash-Window) 전수 복구 규칙
- 2개 이상의 트랜잭션으로 분리된 상태 전이(예: Outbox `PUBLISHED` → Job `PROCESSING`)를 설계할 때는, **모든 비종료 상태(`PENDING`, `PROCESSING`, `FAILED`)**에 대해 "직전 트랜잭션 커밋 직후 프로세스 강제 종료(`kill -9`)" 시나리오를 검토해야 한다.
- 복구 스케줄러(`recoverExpiredLeases` 등)는 `PROCESSING` 임대 만료뿐 아니라, **일정 시간 이상 방치되었고 활성 이벤트가 없는 고아 `PENDING` 상태**까지 회수 대상에 포함해야 한다.

## 3. Redis 분산 락 · 공유 상태 원자성 규칙
- Redis 락(`setIfAbsent`)에 고정 상수(`"1"`, `"locked"`)를 저장하거나 `finally`에서 무조건 `redisTemplate.delete(key)`를 호출하는 것을 금지한다.
- 모든 Redis 락은 **요청별 고유 토큰(UUID)**을 값으로 저장하고, 해제 시 반드시 **Lua 스크립트(`GET == ARGV[1]` 비교 후 `DEL`)**로 소유권을 검증한다.
- 다중 인스턴스 환경에서 공유되어야 하는 제어 상태(Rate Limit, 일일 API 예산, 서킷 공유 카운터)는 JVM 인메모리(`AtomicLong`, `synchronized`, `ConcurrentHashMap`)를 주 저장소로 사용하지 않는다. 인메모리 구현체는 **Redis 장애 시 폴백 용도로만** 허용한다.

## 4. ADR ↔ 실제 구현 일치(ADR Fidelity) 규칙
- `docs/adr/`에 `Accepted`로 기록된 기술 수단(예: Redis `INCRBY`, `SET LOCAL`, `CONCURRENTLY`)을 구현 단계에서 인메모리나 단순화 버전으로 임시 대체한 경우, **절대 `Accepted` / `완료`로 표기하지 않는다.**
- 임시 구현 시 ADR 본문에 `임시 상태(Local Fallback Only)`와 후속 전환 이슈를 명시하고, 실제 분산 구현이 완료된 시점에만 `Accepted`로 마감한다.

## 5. 장애·폴백 경로 실실행 테스트 의무화 (No Untested Catch Blocks)
- 타임아웃 폴백(`statement_timeout`), 크래시 복구(`recoverExpiredLeases`), 락 소유권 불일치, 분산 예산 하드캡 같은 방어 코드는 **최소 1개 이상의 `Testcontainers` 실런타임 회귀 테스트에서 해당 `catch`/복구 분기가 실제로 실행됨을 증명**해야 한다.
- 해피패스만 통과하고 방어 `catch` 블록이 단 한 번도 실행되지 않은 코드는 Stage-Gate 감사를 통과할 수 없다.
