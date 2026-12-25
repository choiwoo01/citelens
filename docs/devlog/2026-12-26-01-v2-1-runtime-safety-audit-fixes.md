# [2026-12-26-01] `v2.1` 런타임 안전성·분산 상태·ADR 정합성 4대 결함 수정 및 거버넌스 보강

- **작성일:** 2026-12-26
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 버전 / 마일스톤:** `v2.1` (런타임 안전성 감사 보강)
- **관련 요구사항:** `FR-202`, `FR-501`, `FR-502`, `NFR-01`, `NFR-03`, `NFR-05`
- **관련 ADR / 문서:** [`ADR-004`](../adr/004-short-lock-lease-and-budget-guard.md), [`ADR-006`](../adr/006-filter-ast-and-dryrun-precision-tradeoff.md), [`DECISION_RETROSPECTIVE.md`](../architecture/DECISION_RETROSPECTIVE.md) (사례 7), [`runtime-safety-and-resilience.md`](../../.agents/rules/runtime-safety-and-resilience.md)

---

## 1. 작업 목표
- `v2.1` 코드베이스 실사에서 확인된 4대 런타임·동시성·ADR 정합성 결함을 수정하고, `Testcontainers`(PostgreSQL 16 + Redis 7) 실장애 회귀 테스트로 모든 방어·복구 분기를 실실행 검증한다.
- 동일 유형의 결함 재발을 막기 위해 상시 거버넌스 규칙(`.agents/rules/runtime-safety-and-resilience.md`), Zero-Trust 감사 9대 확장, 정적 검사 가드(`validate_code_rules.py`) 2종을 영구 반영한다.

## 2. 채팅 Q&A 및 가설 기반 엔지니어링 로그

1. **[작업 1 — `JdbcFilterDryRunAdapter` 타임아웃 폴백 `25P02`]**
   - **가설 (Hypothesis):** `executeDryRun()` 전체를 `@Transactional(readOnly = true)`로 감싼 상태에서 `SET LOCAL statement_timeout`(`SQLState 57014`)이 발생하면 PostgreSQL 트랜잭션이 `ABORTED` 상태가 되고, 같은 트랜잭션 내 `catch` 블록에서 `pg_class.reltuples`를 조회할 때 `25P02` 오류로 500 장애가 발생한다.
   - **검토 대안 및 결정:** `JdbcFilterDryRunAdapter`가 이미 `249/250줄` 상한에 도달했으므로 `mapRow`/`toList`를 동일 Feature 내 `DryRunPaperRowMapper`(`CL-FLT-AOU-004`)로 분리하고, `executeDryRun()`의 `@Transactional`을 제거해 `TransactionTemplate(readOnly=true, PROPAGATION_REQUIRES_NEW)`로 본 쿼리 경계만 격리했다. 롤백 완료 후 바깥 `catch (DataAccessException)`에서 `queryApproximateTotal()`을 실행한다.
   - **검증 결과:** 별도 커넥션으로 `LOCK TABLE papers IN ACCESS EXCLUSIVE MODE`를 걸어 실 `57014` 타임아웃을 유도한 결과, `25P02` 없이 `CountMode.APPROXIMATE`와 근사 건수(`>= 10,000`)가 반환되었으며 락 해제 후 동일 풀 커넥션 재호출도 `CountMode.CAPPED`로 정상 복구되었다.

2. **[작업 2 — `JdbcAnalysisJobOutboxAdapter` 고아 `PENDING` 회수]**
   - **가설 (Hypothesis):** `claimReadyOutboxEvents()`가 `outbox_events`를 `PUBLISHED`로 먼저 커밋한 직후 `acquireLease()` 전에 워커가 종료되면, `recoverExpiredLeases()`가 `PROCESSING`/`FAILED`만 대상으로 삼기 때문에 `analysis_jobs`가 `PENDING` 상태로 영구 방치된다.
   - **결정:** `STALE_PENDING_THRESHOLD_SECONDS = 60L` 기준으로 `status = 'PENDING' AND updated_at < :stalePendingCutoff AND NOT EXISTS (SELECT 1 FROM outbox_events oe WHERE oe.aggregate_id = analysis_jobs.job_id::text AND oe.status = 'READY')` 조건을 추가해 새 `READY` Outbox 이벤트를 재발행하도록 했다.
   - **검증 결과:** `+59s`에서는 `0건`(정상/임계 미도달 보호), `+61s`에서는 크래시 대상 작업만 `1건` 회수되고 대조군(`READY` 보유)은 건드리지 않으며 후속 배치 처리로 `PARTIAL`/`DONE`에 도달함을 확인했다.

3. **[작업 3 — `DailyBudgetTracker` Redis Lua 원자적 예산 가드 (`ADR-004` 정합화)]**
   - **가설 (Hypothesis):** `ADR-004`가 `citelens:budget:openalex:{yyyyMMdd}` 키 기반 원자 합산을 명시함에도 JVM 인메모리 `AtomicLong`을 사용하고 있어, 다중 레플리카·재시작 시 일일 예산 하드캡이 무너진다.
   - **결정:** `ExternalBudgetGuardPort`(`CL-ING-POU-005`)와 `RedisDailyBudgetGuardAdapter`(`CL-ING-AOU-012`)를 신설해 Lua 스크립트(`current + cost > hard_cap → -1`, 아니면 `INCRBY` + `EXPIRE 48h`)로 원자 처리하고, `try/catch`를 Redis 실행 구간으로만 제한해 `EXTERNAL_BUDGET_EXCEEDED` 예외가 로컬 폴백으로 삼켜지지 않도록 했다. Redis 장애 시에는 기존 `DailyBudgetTracker`(`CL-ING-DOM-002`)를 합성 폴백으로 사용한다.
   - **검증 결과:** 서로 다른 2개 인스턴스가 동일 키를 공유하며 `\$0.80` WARN 1회 감지, `\$0.95` 초과 시 `-1`→`EXTERNAL_BUDGET_EXCEEDED` 차단(Redis 값 `850000` 유지, TTL `<= 48h`), 8스레드 동시 경합에서 `1건 허용 / 7건 차단`(`950000` 유지), Redis 장애 주입 시 로컬 `DailyBudgetTracker` 폴백까지 실검증 완료했다.

4. **[작업 4 — Redis 락 UUID 소유자 토큰 + Lua 원자 해제]**
   - **가설 (Hypothesis):** `RedisJobShortLockAdapter`·`RedisFilterAssistCacheAdapter`가 고정 `"1"`을 저장하고 `redisTemplate.delete()`를 무조건 호출해 TTL 만료 후 타 워커 락을 삭제할 수 있다.
   - **결정:** `JobShortLockPort`와 `FilterAssistCachePort`의 획득 반환 타입을 `Optional<String>`(UUID 소유자 토큰), 해제를 `release(..., ownerToken) -> boolean`으로 바꾸고, Lua 스크립트(`GET == ARGV[1]` → `DEL`)로 본인 토큰일 때만 삭제하도록 수정했다. `EnqueueLensAnalysisJobHandler`와 `PreviewFilterPresetsHandler`는 `lockToken.ifPresent(...)`로 정리했다.
   - **검증 결과:** 두 어댑터 모두 락 획득 후 키 값을 타 워커 토큰으로 덮어쓰고 기존 토큰으로 해제했을 때 `false` 반환 및 타 워커 토큰 보존, 정상 토큰으로 해제 시 `true` 반환 및 키 삭제를 확인했다.

5. **[작업 5 — 상시 거버넌스 규칙·Zero-Trust 9대·정적 검사 가드 보강]**
   - 사용자 제공 원문 그대로 `.agents/rules/runtime-safety-and-resilience.md`(`trigger: always_on`)를 신설하고 `GEMINI.md`에 연결했다.
   - `.agents/rules/zero-trust-stage-audit.md` 및 `SKILL.md`를 7대 → **9대 Zero-Trust 감사 체크리스트**(#8 ADR↔코드 일치 감사, #9 장애·폴백·복구 경로 실실행 증거)로 확장했다.
   - `validate_code_rules.py`에 `UNSAFE_REDIS_LOCK_DELETE` 및 `TRANSACTIONAL_DATA_ACCESS_CATCH` 정적 가드를 추가하고, 위반 3건/정상 2건 합성 테스트로 오탐·미탐 0건을 확인했다.

## 3. 구현 및 변경 내역
- **신규 프로덕션 파일 (3개):**
  - `backend/src/main/java/com/citelens/filterassist/adapter/out/persistence/DryRunPaperRowMapper.java` (`CL-FLT-AOU-004`, 63줄)
  - `backend/src/main/java/com/citelens/ingestion/application/port/out/ExternalBudgetGuardPort.java` (`CL-ING-POU-005`, 22줄)
  - `backend/src/main/java/com/citelens/ingestion/adapter/out/cache/RedisDailyBudgetGuardAdapter.java` (`CL-ING-AOU-012`, 127줄)
- **수정 프로덕션 파일 (10개, 전원 250줄 이하 · 예외 표기 0건):**
  - `JdbcFilterDryRunAdapter.java` (`CL-FLT-AOU-002`, 244줄)
  - `JdbcAnalysisJobOutboxAdapter.java` (`CL-JOB-AOU-001`, 231줄)
  - `DailyBudgetTracker.java` (`CL-ING-DOM-002`, 84줄)
  - `OpenAlexBatchAdapter.java` (`CL-ING-AOU-002`, 112줄)
  - `JobShortLockPort.java` (`CL-JOB-POU-002`), `RedisJobShortLockAdapter.java` (`CL-JOB-AOU-002`, 68줄), `EnqueueLensAnalysisJobHandler.java` (`CL-JOB-APP-001`)
  - `FilterAssistCachePort.java` (`CL-FLT-POU-003`), `RedisFilterAssistCacheAdapter.java` (`CL-FLT-AOU-003`, 130줄), `PreviewFilterPresetsHandler.java` (`CL-FLT-APP-001`)
- **회귀 테스트 파일 (4개, +6 신규 테스트):**
  - `FilterAssistAndExp02IntegrationTest.java` (+2: `57014` 타임아웃 폴백·커넥션 복구, Dry-Run 락 타 소유자 보호)
  - `AsyncLensAndExp05IntegrationTest.java` (+2: `+59s/+61s` 고아 `PENDING` 회수, Short-Lock 타 소유자 보호)
  - `RateLimiterAndDblpIntegrationTest.java` (+2: 2개 인스턴스 Redis Lua 공유·8스레드 경합, Redis 장애 시 로컬 폴백)
  - `IngestionAndExp06IntegrationTest.java` (`ExternalBudgetGuardPort` 생성자 반영 및 `citelens:budget:openalex:*` 정리)
- **거버넌스·문서 파일:**
  - `.agents/rules/runtime-safety-and-resilience.md` (신규), `GEMINI.md`, `.agents/rules/zero-trust-stage-audit.md`, `.agents/skills/agent-coding-workflow/SKILL.md`, `.agents/skills/agent-coding-workflow/scripts/validate_code_rules.py`
  - 코드 문서 카드 신규 3건(`CL-FLT-AOU-004`, `CL-ING-POU-005`, `CL-ING-AOU-012`) 및 기존 10건 갱신, `INDEX.json`/`INDEX.md`/`DEPENDENCY_GRAPH.md` 자동 동기화
  - `docs/architecture/DECISION_RETROSPECTIVE.md` (사례 7), `WORK_DASHBOARD.md` (27차)

## 4. 검증 및 수치 (테스트 기록)
- **실행 명령어:**
  ```bash
  python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync
  python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict
  ./backend/gradlew -p backend clean bootJar test --no-daemon
  ```
- **정적 규칙·인덱싱 결과:** 프로덕션 파일 **`192개` / 등록 컴포넌트 `192개`**, 위반 **`0건`**, 드리프트 **`0건`**.
- **신규 정적 가드 자체 회귀:** `UNSAFE_REDIS_LOCK_DELETE` (`*LockAdapter.java`, `*CacheAdapter.java` 락 메서드 차단 / 비-락 `evictQuestion` 통과), `TRANSACTIONAL_DATA_ACCESS_CATCH` (`@Transactional` 내 catch 차단 / 비-`@Transactional` 통과) 5/5 기대 일치.
- **클린 빌드 & 전체 테스트 결과 (`Testcontainers` PostgreSQL 16 + Redis 7 + `ArchUnit`):** **`25 suites / 93 tests` (`fail=0`, `err=0`, `skip=0`)**, `BUILD SUCCESSFUL in 35s`, 단일 실행 JAR `backend/build/libs/app.jar` (`66M`).
- **핵심 검증 요약:**
  | 결함 항목 | 기존 상태 (Before) | 수정 후 검증 (After) |
  | --- | --- | --- |
  | Dry-Run `57014` 타임아웃 폴백 | `@Transactional` 내부 `catch` → `25P02` 위험 | `TransactionTemplate(REQUIRES_NEW)` 분리, 실 `ACCESS EXCLUSIVE` 락 `57014`에서 `APPROXIMATE` 반환 및 풀 복구 |
  | Outbox 선점 후 크래시 `PENDING` | 영구 방치 (`PROCESSING`/`FAILED`만 회수) | `+59s` 미회수(`0`), `+61s` 고아 `PENDING` `1건` 회수·재발행·완료 |
  | 일일 예산 가드 (`ADR-004`) | JVM 인메모리 `AtomicLong` | Redis Lua `citelens:budget:{src}:{yyyyMMdd}` 원자 차감(`TTL 48h`), 2인스턴스·8스레드 경합 `1 허용/7 차단`, 장애 시 로컬 폴백 |
  | Redis 락 해제 소유권 | 고정 `"1"` + 무조건 `redisTemplate.delete` | UUID 토큰 + Lua `GET == ARGV[1]`/`DEL`, 두 어댑터 모두 타 소유자 토큰 보존(`false`) |

## 5. 다음 작업 (Next Step)
- [ ] **`Stage 3 (v2.2)`** 착수 — `App.tsx` 사전 분리, `V9` 인용 문맥·입장(`M-03`), `MainPathAnalyzer`(SPC), `RelatedWorks`, `RetractionBlastRadius`, Evidence Jump Drawer 및 Semantic Scholar 출처 표기
