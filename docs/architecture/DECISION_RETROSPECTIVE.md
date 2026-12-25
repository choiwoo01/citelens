# CiteLens 코드 소유권 및 아키텍처 의사결정 회고 (`DECISION_RETROSPECTIVE.md`)

> AI 에이전트가 구현 초안과 반복 작업을 가속하더라도, **문제 정의 · 경계/제약 설계 · 장애 근본 원인 추적 · AI 실수 교정**의 소유권은 엔지니어에게 있다.
> 본 문서는 CiteLens 개발 과정에서 **문제 정의 · 경계/제약 설계 · 장애 근본 원인 추적 · 초기 구현 오류 교정**의 맥락과 정량 근거를 간결하게 정리한 기술 회고 기록이다.

---

## 사례 1. Spring Boot 3.3.6 `OTEL_TRACING_ENDPOINT=""` 기동 크래시 근본 추적 (16차)
- **문제 상황:** `.env`에 트레이싱 미사용 의도로 `OTEL_TRACING_ENDPOINT=""`를 두자 `citelens-api`가 `IllegalArgumentException: Invalid endpoint, must start with http:// or https://:`로 즉시 종료됨.
- **검토 선택지:** (A) Docker 환경변수에서 키 삭제 (B) Spring Boot `OnPropertyCondition` 동작을 확인해 기본 비활성 값을 표준 sentinel로 교체.
- **결정 이유:** Spring Boot 3.3.6의 `@ConditionalOnProperty(prefix="management.otlp.tracing", name="endpoint")`는 빈 문자열 `""`도 매칭 대상으로 간주(`!"false".equalsIgnoreCase(value)`)하므로, 기본값을 **`false`**로 통일해야 모든 배포 환경에서 재발을 막을 수 있음.
- **정량 결과:** `application.yml`, `application-test.yml`, `.env.example`, `infra/cloudrun/service.yaml` 일괄 수정 후 `citelens-api` 정상 기동 및 `Connection refused` 로그 스팸 0건.
- **한계 / AI 실수 교정:** 초기 AI 스캐폴딩이 관습적으로 `""`를 빈 값(비활성)으로 가정해 넣은 실수였으며, 조건부 빈 등록 바이트코드 계약을 직접 확인해 교정함.

## 사례 2. 외부 LLM HTTP I/O 구간의 `@Transactional` HikariCP 고갈 선제 차단 (14차·19차)
- **문제 상황:** `SearchPapersQueryHandler`와 `BackfillPaperEmbeddingsHandler`가 외부 Gemini HTTP 호출을 수행할 때 클래스/메서드에 `@Transactional`이 걸리면 수초간 DB 커넥션이 점유되어 `HikariCP` 풀이 즉시 고갈됨.
- **검토 선택지:** (A) 커넥션 풀만 대폭 증설 (B) 트랜잭션을 DB 읽기/쓰기 경계로 축소하고 외부 HTTP 구간을 비-트랜잭션으로 분리.
- **결정 이유:** 풀 증설은 PostgreSQL 메모리·경합만 악화시키므로, `BackfillPaperEmbeddingsHandler`(`CL-PPR-APP-002`)는 의도적으로 `@Transactional` 없이 구현하고 DB 어댑터 호출 단위에서만 짧은 커넥션을 사용하도록 강제함.
- **정량 결과:** `333/333` 임베딩 백필(`failed=0`) 및 `EXP-04` `60 VU` 스파이크에서 `Hikari=10 + VirtualThreads=true` 조합으로 대기 최대치 `41.20ms → 17.37ms (-57.8%)`, 에러율 `0.00%`.
- **한계 / AI 실수 교정:** AI가 핸들러 계층에 일괄 `@Transactional`을 붙이는 관성적 안티패턴을 정적 규칙 및 코드 리뷰로 제거함.

## 사례 3. PostgreSQL 플래너 `random_page_cost=4.0` → `1.1` 정합화로 HNSW 자연 선택 (14차)
- **문제 상황:** `EXP-07` `pgvector` HNSW 인덱스를 생성했음에도 플래너가 `Seq Scan`을 선택해 성능이 기대보다 10배 느렸음.
- **검토 선택지:** (A) `enable_seqscan = off` 강제 힌트 (B) HDD 기준 기본값(`4.0`)을 NVMe/SSD 환경과 `docker-compose.yml`에 맞춰 `1.1`로 정합화.
- **결정 이유:** 힌트 남발은 분포 변화 시 역효과를 내므로, 실제 I/O 비용 모델을 정확히 맞추는 것이 정답.
- **정량 결과:** 힌트 없이 `Index Scan using idx_papers_peer_reviewed_embedding_hnsw` 자연 선택, `shared hit 4,629 → 534 (-88.5%)`, 실행 시간 `3.304ms → 0.331ms (9.98×)`.
- **한계 / AI 실수 교정:** `AbstractIntegrationTest`의 Testcontainers 기본 설정이 운영 Compose 설정(`random_page_cost=1.1`)과 달라 테스트 환경에서만 병목이 발생한 차이를 잡아내 양쪽 스펙을 일치시킴.

## 사례 4. 비결정적 테스트(`Map.of`) 및 React 무한 재렌더링 루프 4중 봉쇄 (7차·18차)
- **문제 상황:** `Map.of`의 비결정적 iteration 순서로 WireMock 매칭이 간헐 실패(`F-09`)하고, 프론트엔드 브라우저 테스트에서 `PaperLensPanel ↔ App` 간 `Maximum update depth exceeded` 무한 루프가 발생함.
- **검토 선택지:** (A) 일회성 `useEffect` 의존성 제거 (B) 데이터 모델·부모 콜백·자식 알림·회귀 테스트 4중 방어.
- **결정 이유:** 린트 규칙 회피나 임시 패치는 다음 리팩토링 때 재발하므로, `researchNotebook.ts` 참조 보존 no-op 반환 + `App.tsx` 개별 안정 콜백 + `lastNotifiedRef` + `App.test.tsx` 회귀 테스트로 구조적 봉쇄.
- **정량 결과:** `Vitest 8 files / 18 passed`, 콘솔 경고 0건.
- **한계 / AI 실수 교정:** AI가 `App.tsx`에서 객체 전체를 `useEffect` 의존성으로 넘긴 결함을 실 브라우저 검수로 포착·교정함.

## 사례 5. `v2.1-alpha` OpenAlex S3 실사 · `pgvector 1.0.0-trixie` 다운그레이드 충돌 포착 · `nextval()` 매핑 무결성 (22차, `Stage 1`)
- **문제 상황:**
  1. 문서상 추정 경로(`data/merged_ids/`)가 실제 `2026-10-14` OpenAlex S3 공개 버킷에는 없고 `deleted_ids.csv.gz`는 `data/parquet/works/` 아래, `merged_ids`는 `legacy-data/merged_ids/works/` 아래에 위치함.
  2. 초기 `merge_staging.sql`이 `INSERT ... RETURNING id` 순서에 의존하는 잠재 매핑 버그를 포함함.
  3. 계획 문서의 권장값(`pgvector:0.8.4-pg16`, Bookworm `glibc 2.36`)을 적용하자, 기존 부동 태그 볼륨(`citelens_pg_data`)이 이미 **`vector 1.0.0 / glibc 2.41` (Trixie)**로 생성되어 있어 `has no update path from version "1.0.0" to version "0.8.4"` 오류와 콜레이션 불일치 경고가 발생함.
- **검토 선택지:** (A) 볼륨 삭제 후 `0.8.4` 재생성(기존 333편·임베딩·관점 소실) (B) 실 S3 listing·DuckDB `DESCRIBE` 실사 + `nextval()` 선할당 + **`pgvector/pgvector:1.0.0-pg16-trixie`** 고정 및 `V7` 버전 비교 `DO $$` 가드 적용.
- **결정 이유:** 기존 데이터 보존과 콜레이션 일관성이 최우선이며, `1.0.0`은 `CVE-2026-3172`와 `0.8.3`/`0.8.4` 패치를 모두 포함한다. 또한 `citelens` 데모 DB(333편) 오염 방지를 위해 `load_postgres_copy.sh` 기본 대상을 `citelens_scale`로 격리함.
- **정량 결과:** 실 OpenAlex S3 `5,000`편 추출(`45.568s`, API 크레딧 `0건`), `citelens_scale` 1차 `COPY` 적재 **`2,973ms`** → 2차 재실행 **`1,302ms`**(`replay_dupes=0`, `orphan_edges=0`), `metrics-only` 500건 **`492ms`**, `citelens` 333편 콜레이션 경고 `0건` 보존, Backend `84/84` · Frontend `18/18` · ETL 단위 테스트 `2/2` 통과.
- **한계 / AI 실수 교정:** 부동 태그(`pg16`) 사용으로 인해 버전 상승을 사전에 인지하지 못한 점을 고정 태그(`1.0.0-pg16-trixie`)로 교정했으며, `pgvector 1.0`의 `hnsw.iterative_scan` 기본값(`strict_order`)에 따라 `Stage 2` `V8` 검색 어댑터에서 `relaxed_order` 명시를 강제함.

## 사례 6. `Stage 2~8` 구현 전 코드베이스 프리모템 감사로 6대 숨은 결함 선제 차단 (24차)
- **문제 상황:** 대규모 확장 구현 착수 전 실제 코드(`JdbcPaperVectorSearchAdapter`, `JdbcCitationSubgraphAdapter`, `JdbcAnalysisJobOutboxAdapter`, `OutboxPollingScheduler`, `App.tsx`, `V3/V4`)를 전수 실사하자, 계획서대로 구현했을 때 터질 6대 구조 충돌이 확인됨: ① `SET LOCAL` autocommit 소멸, ② `FORWARD` 역방향 인덱스 `base_edge_score DESC` 누락, ③ `uq_analysis_jobs_idempotency`와 DLQ 재처리 충돌, ④ 서버리스 `202` 응답 직후 CPU 동결, ⑤ `NFR-07` 2문장 상한 vs Evidence Jump 컨텍스트 충돌, ⑥ Spring Security 추가 시 기존 84개 테스트 일괄 `401` 실패.
- **검토 선택지:** (A) 구현 중 장애가 날 때마다 임시 패치 (B) 단일 진실 공급원([`V2_1_TO_V3_0_ENGINEERING_MARGINS.md`](../specs/V2_1_TO_V3_0_ENGINEERING_MARGINS.md))에 12대 설계 마진(`M-01`~`M-12`), `V8`~`V12` DDL 청사진, API 계약 동결, 임계 파일 분리 맵을 선행 고정.
- **결정 이유:** AI 에이전트 구현 속도가 빠를수록 모호한 경계 조건 하나가 수백 줄의 재작업과 테스트 회귀를 유발함. 특히 `fencing_token` 단조 증가, Flyway 10 `transactional-lock=false` + `.sql.conf`, Redis `connect-timeout=300ms`, 비로그인 서명 토큰 워크스페이스(`SHA-256` 해시)까지 사전에 못 박아 의사결정 혼란을 0으로 줄임.
- **정량 결과:** `M-01`~`M-12` 12개 마진, `V8`~`V12` 5개 마이그레이션 청사진, 12개 REST 계약 매트릭스 확정 및 자동 링크·ID·거버넌스 검증 100% 통과.
- **한계 / AI 실수 교정:** 기존 Planning 단계의 추상 문장("`on-demand` Outbox", "Evidence Jump 앞뒤 컨텍스트", "Admin RBAC")이 코드 실사 없이는 바로 구현 결함으로 이어질 뻔한 점을 프리모템 감사로 사전 차단함.

## 사례 7. `v2.1` 런타임 안전성·분산 상태·ADR 정합성 4대 결함 감사 및 정적 가드 봉쇄 (27차)
- **문제 상황:** `v2.1` 코드베이스 실사 결과, 해피패스 테스트는 모두 통과했지만 장애·크래시·다중 레플리카 경계에서 터지는 4대 잠재 결함이 발견됨:
  1. `JdbcFilterDryRunAdapter`(`CL-FLT-AOU-002`): `@Transactional(readOnly = true)` 내부에서 `SET LOCAL statement_timeout`(`57014`) 예외를 `catch`한 뒤 동일 트랜잭션에서 `pg_class.reltuples`를 조회 → PostgreSQL `ABORTED` 상태에서 **`25P02`** 오류 발생 위험.
  2. `JdbcAnalysisJobOutboxAdapter`(`CL-JOB-AOU-001`): `claimReadyOutboxEvents()`가 `outbox_events`를 `PUBLISHED`로 먼저 커밋한 뒤 `acquireLease()` 직전 워커 크래시 시 `analysis_jobs`가 `PENDING` 상태로 영구 방치됨(`recoverExpiredLeases()`가 `PROCESSING`/`FAILED`만 회수).
  3. `DailyBudgetTracker`(`CL-ING-DOM-002`): `ADR-004`·SRS §5.5는 Redis `citelens:budget:openalex:{yyyyMMdd}` 원자 집계를 명시하나, 실제 코드는 JVM 인메모리 `AtomicLong`이라 재시작·다중 레플리카 시 예산 하드캡이 깨짐.
  4. `RedisJobShortLockAdapter`·`RedisFilterAssistCacheAdapter`: 락 값으로 고정 상수 `"1"`을 저장하고 `finally`에서 무조건 `redisTemplate.delete()`를 호출해, TTL 만료 후 타 워커가 획득한 락을 삭제할 위험이 있음.
- **검토 선택지:** (A) 개별 버그만 일회성 패치 (B) 런타임 수정 + **실장애 `Testcontainers` 회귀 테스트 6종** + 상시 규칙(`runtime-safety-and-resilience.md`) + `zero-trust-stage-audit.md` 9대 확장 + `validate_code_rules.py` 정적 차단 가드 2종 동시 도입.
- **결정 이유:** 방어 `catch`/복구 분기는 해피패스 테스트로는 단 한 번도 실행되지 않아 재발 가능성이 높음. 따라서 코드 수정(`TransactionTemplate(REQUIRES_NEW)` 롤백 경계 분리 + `DryRunPaperRowMapper` 분리, 60초 고아 `PENDING` 회수, `ExternalBudgetGuardPort` + `RedisDailyBudgetGuardAdapter` Lua 스크립트·폴백 합성, UUID 토큰 + Lua `GET == ARGV[1]`/`DEL`)과 정적·거버넌스 강제 장치(`UNSAFE_REDIS_LOCK_DELETE`, `TRANSACTIONAL_DATA_ACCESS_CATCH`)를 한 번에 고정함.
- **정량 결과:** Backend 클린 빌드 **`25 suites / 93 tests` (`fail=0`, `err=0`, `app.jar 66M`)** — `LOCK TABLE papers IN ACCESS EXCLUSIVE MODE`로 실 `57014` 유도 시 `25P02` 없이 `APPROXIMATE` 반환 및 풀 커넥션 재사용 검증, `+59s` 미회수 / `+61s` 고아 `PENDING` 정확히 `1건` 회수·완료, 2개 `RedisDailyBudgetGuardAdapter` 공유·8스레드 동시 경합 `1건 허용 / 7건 차단`(`950000` 유지)·Redis 장애 시 로컬 폴백 검증, 두 락 어댑터 모두 타 소유자 토큰 보존 검증, 거버넌스 **`192/192` 위반 0건**.
- **한계 / AI 실수 교정:** `ADR-004`가 `Accepted`로 표기되어 있었음에도 초기 구현에서 인메모리 `AtomicLong`과 고정 `"1"` 락이 그대로 통과된 원인은 해피패스 편중 테스트와 ADR↔코드 대조 부재였으며, `zero-trust-stage-audit.md` #8·#9 및 `runtime-safety-and-resilience.md` 5대 불변식으로 상시 차단함.
