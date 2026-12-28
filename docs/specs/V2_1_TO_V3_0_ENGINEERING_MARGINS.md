# CiteLens `v2.1` → `v3.0` 구현 전 프리모템 감사 및 설계 마진 규격 (`M-01` ~ `M-12`)

- **작성일:** `2026-12-24` (`24차`, `Stage 2` 착수 전)
- **목적:** `Stage 2 ~ Stage 8` 구현 과정에서 발생할 수 있는 **스키마 충돌·트랜잭션 함정·저작권/보안 리스크·파일 크기 상한 초과·클라우드 비용 누수·의사결정 모호성**을 코드 실사 기반으로 사전 제거하고, **정량 마진·계약·파일 분리 경계**를 단일 진실 공급원(SSOT)으로 고정한다.
- **연관 문서:** [프로젝트기획.md](../프로젝트기획.md) (`v0.6`) · [EXPERIMENTS_MATRIX.md](../benchmarks/EXPERIMENTS_MATRIX.md) · [ADR-011](../adr/011-openalex-s3-duckdb-etl-and-zero-downtime-flyway.md) · [ADR-017](../adr/017-zero-cost-finops-cloud-neutral-deployment.md) · [DECISION_RETROSPECTIVE.md](../architecture/DECISION_RETROSPECTIVE.md)

---

## 1. 12대 잠재 지뢰 및 고정 설계 마진 (`M-01` ~ `M-12`)

### `M-01` (`Stage 2 / V8`) — `SET LOCAL` Autocommit 무력화 · `halfvec` 표현식 일치 · Flyway 10.x 비-트랜잭션 인덱스
- **코드 실사 근거:** [`JdbcPaperVectorSearchAdapter.java`](../../backend/src/main/java/com/citelens/paper/adapter/out/persistence/JdbcPaperVectorSearchAdapter.java) (`CL-PPR-AOU-003`)의 `searchByVector()`에 현재 `@Transactional`이 없다. JDBC 기본 `autocommit=true` 상태에서는 `SET LOCAL hnsw.iterative_scan = relaxed_order;`가 실행 직후 즉시 소멸해 **조용히 무시된다.**
- **고정 설계 마진:**
  1. `searchByVector()`에 **`@Transactional(readOnly = true)`** 선언(외부 Gemini 임베딩 HTTP 호출은 호출자인 `CL-PPR-APP-001` `SearchPapersQueryHandler`에서 트랜잭션 외부 유지).
  2. 동일 트랜잭션 내에서 쿼리 직전 반드시 실행:
     ```sql
     SET LOCAL hnsw.iterative_scan = relaxed_order;
     SET LOCAL hnsw.max_scan_tuples = 20000;
     ```
     *(`pgvector 1.0.0` 기본값이 `strict_order`이므로 `relaxed_order` 명시가 필수다.)*
  3. 표현식 인덱스 매칭을 위해 `ORDER BY` 절을 인덱스 식과 1:1 일치시킨다:
     `(embedding::halfvec(768)) <=> CAST(:queryEmbedding AS halfvec(768)) ASC`.
  4. **Flyway 10.x / Spring Boot 3.3.6 정확한 비-트랜잭션 설정:**
     - `application.yml`에 `spring.flyway.postgresql.transactional-lock: false` 추가.
     - 동반 설정 파일 `V8__halfvec_hnsw_and_facet_materialized_views.sql.conf`에 `executeInTransaction=false` 기재.
     - `V8` SQL 본문 내부에 `BEGIN ... COMMIT`을 넣지 않아 [`load_postgres_copy.sh`](../../scripts/etl/load_postgres_copy.sh)의 `psql` autocommit 적용과 동일하게 동작하도록 보장한다. *(정적 검증기 `validate_code_rules.py`는 `.sql`만 검사하므로 `.sql.conf` 충돌 없음.)*
  5. **인덱스 컷오버 규칙 (이중 RAM 점유 방지):** `EXP-08`에서 `vector` vs `halfvec` 비교 측정 완료 후에만 구 인덱스 `idx_papers_peer_reviewed_embedding_hnsw`를 `DROP INDEX CONCURRENTLY`로 제거한다. 생성 직후 반드시 `SELECT indisvalid FROM pg_index`로 `true`를 검증하고 실패(`INVALID`) 시 `DROP INDEX CONCURRENTLY` 후 재생성한다.
- **검증 게이트:** `Testcontainers`에서 5% 선택도 필터링 벡터 검색 시 10/10건 반환(`Recall@10 >= 0.94`) 및 `EXPLAIN (ANALYZE, BUFFERS)`에서 `halfvec` HNSW Index Scan 자연 선택 확인.

### `M-02` (`Stage 2 / V8`) — `FORWARD` 역방향 Top-M 인덱스 누락 · 500K 계층 샘플링 품질 · MV 리프레시 락
- **코드 실사 근거:** [`JdbcCitationSubgraphAdapter.java`](../../backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcCitationSubgraphAdapter.java) (`CL-TRE-AOU-001`)의 `FORWARD_RECURSIVE_SQL`은 `WHERE cited_paper_id = ? ORDER BY base_edge_score DESC, citing_paper_id ASC LIMIT 25`를 수행하지만, [`V2__init_citation_edges.sql`](../../backend/src/main/resources/db/migration/V2__init_citation_edges.sql) (`CL-TRE-SQL-001`)의 `idx_citation_edges_reverse_covering (cited_paper_id, citing_paper_id)`에는 `base_edge_score DESC`가 없다. 50만 편 규모 허브 논문에서는 메모리 정렬 폭발이 발생한다.
- **고정 설계 마진:**
  1. `V8`에 **`CREATE INDEX CONCURRENTLY idx_citation_edges_reverse_top_m ON citation_edges (cited_paper_id, base_edge_score DESC, citing_paper_id);`** 추가.
  2. **500K OpenAlex S3 계층 샘플링 품질 게이트:** `Stage 1` 스모크 tail 샤드(`part_0159`)에서 `PREPRINT` 비중이 높고(`95.5%`) 내부 간선이 `0건`이었던 한계를 해결하기 위해, [`extract_openalex_s3.py`](../../scripts/etl/extract_openalex_s3.py)에 `--min-citations` 및 다중 샤드 계층 추출 옵션을 추가한다. `citelens_scale` 500K 코퍼스는 최소 **동료심사 비중 `>= 55%`**, **내부 연결 간선 `>= 1,500,000건`**, **피인용 허브(`in-degree >= 500`) 실재**를 통과해야 `EXP-08` 공식 벤치마크로 인정한다.
  3. **Materialized View 동시성 마진:** `mv_paper_facet_stats`와 `mv_citation_hub_stats`는 `REFRESH MATERIALIZED VIEW CONCURRENTLY` 필수 요건인 **비-부분(non-partial)·순수 컬럼 `UNIQUE INDEX`**를 포함하며, 리프레시 진입 시 **`pg_try_advisory_lock(hashtext('citelens_mv_refresh'))`**로 중첩 실행을 차단(경합 시 블로킹 대기 대신 `409 Conflict` / skip 반환)한다.
- **검증 게이트:** `EXPLAIN`에서 `FORWARD` 3홉 쿼리의 `Sort` 제거 확인, MV 동시 2스레드 리프레시 경합 테스트 통과.

### `M-03` (`Stage 3 / V9`) — `NFR-07` 저작권 2문장 상한 vs Evidence Jump Drawer · 인용 문맥 비대화 · 그래프 연산 상한
- **코드 실사 근거:** 기존 `NFR-07`은 *"영속 DB에 검증용 단문 인용구(최대 2문장)만 보관"*으로 제한되어 있어, `Stage 3`의 **Evidence Jump Drawer(앞뒤 1~2문장 컨텍스트 노출)**와 문언상 충돌한다.
- **고정 설계 마진:**
  1. **`NFR-07` 개정 발췌 마진 (`paper_lenses` `schema_version = 1` 하위 호환 JSONB 확장):**
     - `verbatimQuote`: 핵심 근거 **최대 2문장 / 600자 이하**
     - `contextBefore`: 선택적 **최대 1문장 / 300자 이하**
     - `contextAfter`: 선택적 **최대 1문장 / 300자 이하**
     - `oaSourceUrl`: OA 원문 링크 (외부 바로가기용)
     - **절대 불변식:** 근거 항목 1개당 **총 `<= 4문장`, `<= 1,200자`**. 원문 전체 섹션·TEI XML·PDF 파일은 DB에 절대 영속하지 않는다.
  2. **`citation_contexts` (`V9`) 저장 상한:** S2 인용 문맥 JSONB는 간선당 **최대 2스니펫, 각 `<= 500자` (총 `<= 1,000자`)**로 절삭 저장해 수백만 간선 디스크 비대화를 차단한다.
  3. **그래프 알고리즘 연산 마진:**
     - `MainPathAnalyzer` (SPC): 가지치기된 DAG(`<= 250노드`, `<= 1,000간선`)에서 위상 DP $O(V+E)$ 메모리 계산(`< 2ms`), 핵심 읽기 경로 **`3~5편`** 반환.
     - `RelatedWorks` (Co-citation Prior / Bibliographic Coupling Derivative): `SET LOCAL statement_timeout = '400ms'`, 시드 1홉 `LIMIT 50`, 최종 출력 `LIMIT 15`, Redis 캐시 TTL `30m`.
     - `RetractionBlastRadius`: `FORWARD` 1~3홉 제한(홉당 `LIMIT 30`, 총 `<= 100편`), `METHODOLOGY`/`RESULT` 의도 간선 우선 강조.
  4. **S2 라이선스 출처 표기 (`NFR-07`):** 프론트 푸터, `README.md`, MCP 응답에 `https://www.semanticscholar.org/?utm_source=api` 링크 및 Semantic Scholar 표기를 필수 포함한다.

### `M-04` (`Stage 4 / V10`) — Diff Lens 캐시 노후화 · `AUTHOR_TRAJECTORY` 비용 상한 · OWASP API7 SSRF 차단
- **코드 실사 근거:** Diff Lens 종합 카드 캐시 키를 `SHA-256(sorted(paperIds) + promptVersion)`으로만 구성하면, 특정 논문이 `ABSTRACT_ONLY`에서 `FULL_TEXT_VERIFIED`로 업그레이드된 뒤에도 구 종합 결과가 계속 반환된다.
- **고정 설계 마진:**
  1. **Diff Lens (`FR-403`):** 참여 논문 **`2 <= size <= 5`**, `RETRACTED`/`EXCLUDED_NOISE` 포함 시 **`422` 거부**. 1차 5축 매트릭스는 DB 조회만으로 **LLM 0회(`< 20ms`)** 반환. 미분석 논문 일괄 큐잉은 `CL-JOB-PIN-001` (`EnqueueLensAnalysisJobUseCase`, 허용된 타 Feature `port.in`)으로 `<= 5건`만 수행. 종합(`includeSynthesis=true`)은 저장된 관점 `>= 2건`일 때만 허용하며 캐시 키는 **`SHA-256(sorted(paperIds) + ":" + promptVersion + ":" + sorted(paperId:sourceMode:createdAtEpoch))`**로 고정해 업그레이드 시 자동 무효화한다.
  2. **`AUTHOR_TRAJECTORY` (`FR-404`):** `openalex_author_id`당 동료심사 대표작 **`2 <= papers <= 6`**(`ORDER BY published_year ASC, citation_count DESC LIMIT 6`), 이미 저장된 `paper_lenses` JSONB만 소비(PDF 인라인 재파싱 금지, 입력 `< 5K tokens`).
  3. **실시간 DOI/arXiv Import (`FR-103`) & SSRF (`API7`):**
     - 허용 입력: 정규 DOI(`10.\d{4,9}/...`), arXiv ID, 또는 화이트리스트 `https://` 호스트(`doi.org`, `dx.doi.org`, `arxiv.org`, `export.arxiv.org`, `api.openalex.org`, `api.semanticscholar.org`, `www.ebi.ac.uk`).
     - 전용 `RestClient`: `HttpClient.Redirect.NEVER` + 수동 홉 검증(최대 2홉), DNS 해석(`InetAddress.getAllByName`) 후 최종 IP가 루프백·사설·링크로컬·메타데이터 대역(`127.0.0.0/8`, `10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, `169.254.0.0/16`, `0.0.0.0`, `::1`, `fc00::/7`, `fe80::/10`)이면 즉시 차단.
     - 응답 크기·타임아웃 상한: 메타데이터 JSON/XML **`<= 5 MB`**, OA PDF **`<= 25 MB`**, `connectTimeout=3s`, `readTimeout=8s`.

### `M-05` (`Stage 5 / V11`) — 서버리스 `on-demand` CPU 스로틀링 · SSE 6대 방어 · 3계층 캐시 오탐 킬스위치
- **코드 실사 근거:** [`OutboxPollingScheduler.java`](../../backend/src/main/java/com/citelens/analysisjob/adapter/in/web/OutboxPollingScheduler.java) (`CL-JOB-AIN-003`)를 끄는 `ADR-017` `prod-free` 모드에서 단순히 `202 Accepted` 반환 직후 백그라운드 스레드를 띄우면, 요청 기반 빌링 환경(Cloud Run/Koyeb/Azure)은 **응답 직후 컨테이너 CPU를 동결(throttle)**시켜 작업이 멈춘다.
- **고정 설계 마진:**
  1. **`dispatch-mode=on-demand` 실행 계약:** 폴러는 완전히 비활성화(`0` 유휴 DB/Redis 호출)하되, 클라이언트가 **`GET /api/v1/jobs/{jobId}/stream` SSE를 여는 동안** 컨테이너 CPU가 활성 유지되므로 해당 스트림 진입 시 **단건 `jobId`를 바운디드 `Semaphore(maxPermits = 4)` Virtual Thread로 즉시 실행**한다.
  2. **SSE 운영 마진:** `SseEmitter(120_000L)`, `heartbeat` `15s`, 생성 직후 `event: connected` 즉시 송신, 응답 헤더 `X-Accel-Buffering: no` + `Cache-Control: no-cache, no-transform`, 인스턴스당 동시 SSE 상한 **`50`**(`512MB` 프로필 **`20`**, 초과 시 `503` + `Retry-After: 5`). `Last-Event-ID` 복구 시 `analysis_job_events WHERE event_id > :lastId` 재생 후 라이브 리스너에 연결하며 단조 증가 `event_id > lastSentId`로 중복을 제거한다(24시간 보존 정리).
  3. **3계층 LLM 캐시 마진 (`EXP-09`):** Tier 1 정규화 정확 해시(FPR `0%`) → Tier 2 Gemini 암시적 프리픽스 캐시(정적 프롬프트+스키마 `>= 1,024 tokens` 전방 배치) → Tier 3 시맨틱 캐시(`FilterAssist` 전용, 임계치 **`>= 0.97`**, 하드 제약 네임스페이스 `domainProfile|peerReviewedOnly|years|venues|negationFlag` 격리, 1~5% 비동기 LLM-as-a-Judge 감사, **FPR `> 0.5%` 감지 시 자동 비활성 킬스위치**).

### `M-06` (`Stage 6 / V11`) — `analysis_jobs` `UNIQUE` 제약 vs DLQ 재처리 · `fencing_token` · OTel Span Links
- **코드 실사 근거:** [`V4__init_analysis_jobs_and_outbox.sql`](../../backend/src/main/resources/db/migration/V4__init_analysis_jobs_and_outbox.sql)의 `uq_analysis_jobs_idempotency (paper_id, target_mode, schema_version, prompt_version)` 때문에 DLQ 재처리 시 새 행을 `INSERT`할 수 없다. 또한 현재 `completeJobWithFencing`은 `locked_until > :now`만 검사해 시계 오차나 빠른 재임대 경합 시 단조 증가 토큰 검증이 없다.
- **고정 설계 마진:**
  1. `V11`에서 `analysis_jobs`에 **`fencing_token BIGINT NOT NULL DEFAULT 0`** 추가. `acquireLease`마다 `+1` 증가시키고 `complete`/`fail`/`dlq` SQL은 반드시 `AND fencing_token = :token` 조건을 검증한다.
  2. `analysis_job_dlq`는 원본 불변 스냅샷(`raw_payload`, `original_error_code`, `original_error_stack <= 8 KB`, `attempt_history`, `redrive_count`, `status: QUARANTINED | REDRIVEN | RESOLVED`)을 별도 보존한다.
  3. **DLQ 재처리 계약:** `UPDATE analysis_jobs SET status='PENDING', retry_count=0 WHERE job_id=:jobId AND status='DLQ'` + 신규 Outbox 행 발행 + DLQ 상태 `REDRIVEN` 전이(일괄 배치 상한 **`<= 20건`**, 이미 `REDRIVEN`/`RESOLVED`인 항목 재시도 시 **`409 Conflict`**).
  4. **OTel Span Links & 메트릭 위생:** `application.yml`에 `management.tracing.propagation.type: w3c` 및 **`management.otlp.metrics.export.enabled: false`** 명시. `OutboxTracePropagator` (`CL-JOB-AOU-004`, 신규 예정)가 네이티브 `io.opentelemetry.api.OpenTelemetry`로 `traceparent`를 주입/추출해 배치 폴러 스팬에 `spanBuilder.addLink(ctx)`로 연결한다. `paperId`, `jobId`, `clientIp`는 Prometheus 태그 **전면 금지**(Span Attribute 전용)하고 외부 공개 요청의 비신뢰 `traceparent` 헤더는 경계에서 제거한다.

### `M-07` (`Stage 6`) — Spring Security 도입 시 기존 84개 테스트 충돌 · OWASP · Toxiproxy Fail-Fast
- **코드 실사 근거:** `spring-boot-starter-security` 추가 시 기본값으로 모든 엔드포인트가 잠겨 기존 통합 테스트와 공개 탐색 API가 일괄 `401`로 깨진다. 또한 현재 `application.yml`에는 `spring.data.redis.timeout: 300ms`만 있고 **`connect-timeout`**이 없어 Toxiproxy 연결 지연 시 스레드 점유 위험이 있다.
- **고정 설계 마진:**
  1. `AdminSecurityConfig` (`CL-SHR-CFG-005`, 신규 예정): `STATELESS`, `csrf.disable()`, RFC 7807 `AuthenticationEntryPoint`/`AccessDeniedHandler` 적용. 공개 탐색 API 및 `/actuator/health/**`는 `permitAll()`, **`/api/v1/admin/**`만 `hasRole("ADMIN")`** (`X-Admin-Api-Key` 상수시간 `MessageDigest.isEqual` 검증 + `admin_audit_logs` 기록). `application-test.yml`에 `citelens.security.admin-api-key: test-admin-key` 지정 및 기존 관리자 통합 테스트 2종(`SeedIngestionEndpointIntegrationTest`, `PaperEmbeddingBackfillIntegrationTest`) 헤더 추가 + `401`/`403` 전용 테스트 신설.
  2. **API4 IP Rate Limit (`ClientRateLimitFilter`, `shared/adapter/in/web/`):** `/filter-assist/preview` **`20/min`**, `/lens/jobs` & Diff Lens 종합 **`10/min`**, `/papers/import` **`5/min`** → 초과 시 `429` + `Retry-After` 반환. Redis 단절 시 인메모리 절반 속도 폴백([`RedisLuaRateLimiterAdapter.java`](../../backend/src/main/java/com/citelens/ingestion/adapter/out/cache/RedisLuaRateLimiterAdapter.java) 패턴 동일).
  3. **Redis Fail-Fast:** `spring.data.redis.connect-timeout: 300ms` 및 `timeout: 300ms` 병기해 Toxiproxy `1500ms + 300ms jitter` 주입 시 `<= 350ms` 내 즉시 DB 폴백한다.

### `M-08` (`Stage 2~7`) — 파일 크기 상한 임박 목록 및 사전 분리 맵 (OOP 거버넌스 위반 0건)
- **실사 줄 수 경보 (Java 상한 `250줄`, TS/TSX 상한 `220줄`):**
  - [`JdbcAnalysisJobOutboxAdapter.java`](../../backend/src/main/java/com/citelens/analysisjob/adapter/out/persistence/JdbcAnalysisJobOutboxAdapter.java) (`CL-JOB-AOU-001`): **`221 / 250줄`** (여유 29줄)
  - [`JdbcPaperLensAdapter.java`](../../backend/src/main/java/com/citelens/lens/adapter/out/persistence/JdbcPaperLensAdapter.java) (`CL-LNS-AOU-001`): **`219 / 250줄`** (여유 31줄)
  - [`JdbcCitationSubgraphAdapter.java`](../../backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcCitationSubgraphAdapter.java) (`CL-TRE-AOU-001`): **`188 / 250줄`** (여유 62줄)
  - [`SemanticScholarEnrichmentAdapter.java`](../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/SemanticScholarEnrichmentAdapter.java) (`CL-ING-AOU-011`): **`185 / 250줄`** (여유 65줄)
  - [`App.tsx`](../../frontend/src/App.tsx) (`CL-SHR-CMP-001`): **`174 / 220줄`** (여유 46줄)
- **필수 사전 분리 계획 (위 파일에 기능 누적 금지):**
  - `Stage 2`: MV 리프레시는 신규 `RefreshMaterializedViewsHandler` (`CL-PPR-APP-003`) 및 전용 어댑터로 분리.
  - `Stage 3`: RelatedWorks/RetractionImpact는 `JdbcRelatedWorksAdapter`·`JdbcRetractionImpactAdapter`, S2 문맥 수집은 `SemanticScholarCitationContextAdapter` (`CL-ING-AOU-012`)로 분리.
  - `Stage 4`: Diff Lens·저자 궤적은 `JdbcDiffLensAdapter`·`JdbcAuthorTrajectoryAdapter`로 분리.
  - `Stage 5~7`: SSE 이벤트·DLQ·OTel·Redis Streams는 `JdbcJobEventAdapter`·`JdbcDlqRepositoryAdapter`·`OutboxTracePropagator` (`CL-JOB-AOU-004`)·`RedisStreamsJobBrokerAdapter` (`CL-JOB-AOU-005`)로 분리.
  - `Frontend`: `Stage 3~4` 패널 추가 전 `App.tsx`에서 `AppHeader.tsx` (`CL-SHR-CMP-003`)와 `useUrlDeepLink.ts` (`CL-SHR-HOK-003`)를 먼저 추출하고 워크벤치 탭 레이아웃으로 정리한다.
- **정적 규칙 준수 확인:** `OncePerRequestFilter` 상속 클래스는 `domain`/`application`이 아닌 `shared/adapter/in/web/`(또는 `shared/config/`)에 배치해 `FORBIDDEN_INHERITANCE`를 회피한다. 모든 UseCaseHandler는 공개 메서드 **1개** 원칙(예: `RedriveDlqJobHandler.redrive(Command)`가 `List<Long> dlqIds`로 단건·배치 동시 처리)을 지킨다.

### `M-09` (`Stage 7`) — 다중 레플리카 `EXP-11` 공정 비교 및 Redis Streams 전환 계약
- **고정 설계 마진:** `citelens.jobs.broker=outbox | redis-streams` 전략 패턴(`JobBrokerStrategy`). `redis-streams` 모드는 DB 커밋 직후 `XADD` 발행(Outbox 릴레이 안전망 병행) → `XREADGROUP GROUP citelens-workers <instanceId>` → `XAUTOCLAIM` (`min-idle-time 90s` 고아 작업 회수) → 처리 확정 후 `XACK`.
- **공정 `EXP-11` 벤치마크 프로토콜:** `nginx` + `api-1` + `api-2` 구성, WireMock LLM 지연 `200ms` 고정, 동시 잡 **`500건`**에서 두 브로커의 처리량(`jobs/s`), 지연 `p95`, PostgreSQL CPU, 중복 실행(`0건`), 진행 중 `docker stop citelens-api-1` 강제 종료 시 SSE `Last-Event-ID` 유실(`0건`)을 동일 조건으로 비교한다.

### `M-10` (`Stage 7 / V12`) — 비로그인 연구 워크스페이스(PRISMA · 워치리스트) 서명 토큰 및 무료 한도
- **코드 실사 근거:** 기존 SRS §1("비로그인 즉시 탐색")과 DB 영속 워크스페이스(`research_workspaces`, `paper_watchlist`) 사이의 인증 공백.
- **고정 설계 마진:**
  - `POST /api/v1/workspaces`가 `{workspaceId, writeToken (UUIDv4 원문 1회 반환, DB에는 SHA-256 해시만 저장), shareSlug}`를 발급해 브라우저 `localStorage`에 보관한다.
  - 변경 요청은 **`X-Workspace-Token`** 헤더로 소유권을 검증하고, 읽기 전용 공유는 **`GET /api/v1/workspaces/shared/{shareSlug}`**로 제공한다(개인정보·이메일·로그인 수집 `0건`).
  - 무료 티어 비대화 방지 한도: 워크스페이스당 논문 **`<= 200편`**, 워치리스트 **`<= 50편`**, 논문당 메모 **`<= 2,000자`**.

### `M-11` (`Stage 7`) — Read-Only CiteLens MCP 서버 격리 및 응답 상한
- **고정 설계 마진:** 최상위 독립 디렉터리 `mcp-server/`에 배치(`frontend/src`, `backend/src` 외부이므로 거버넌스 스크립트·Vite 빌드 무간섭, CI 별도 잡 `npm --prefix mcp-server test`). Read-Only 공개 REST API만 소비하며 `X-Admin-Api-Key`·DB·LLM 시크릿 접근을 금지한다. 도구당 응답 크기 상한 **`<= 16 KB`**, 모든 응답에 `reviewStatus`·`sourceMode`·`Semantic Scholar/OpenAlex` 출처 필드를 강제한다.

### `M-12` (`Stage 6 & 8`) — 호스트 15 GiB 메모리 예산 및 `512MB` 초경량 Cloud-Free JVM 사이징
- **로컬 15 GiB 호스트 예산 (`Swap: 0B` 불변식):**
  - `app + observability`: PG(`4g`) + Redis(`256m`) + API(`1g`) + Prometheus(`384m`) + Tempo(`512m`) + Grafana(`384m`) ≈ **`6.5 GiB` 피크**.
  - `ha` 2레플리카: PG(`4g`) + Redis(`256m`) + API-1(`1g`) + API-2(`1g`) + Nginx(`128m`) ≈ **`6.4 GiB` 피크**.
- **`512MB` Cloud-Free JVM 프로필 (`ADR-017` — Koyeb/Render `512MB` 검증용):**
  - `JAVA_TOOL_OPTIONS="-Xms128m -Xmx280m -XX:MaxMetaspaceSize=128m -XX:+UseSerialGC -XX:ReservedCodeCacheSize=48m"` + Spring Boot 3.3 CDS 활성화
  - `HIKARI_MAX_POOL_SIZE=5`, `HIKARI_MIN_IDLE=0`, `maxConcurrentStreams=20`, `GROBID_ENABLED=false`, `dispatch-mode=on-demand`
  - 검증 기준: 로컬 Docker `mem_limit: 512m`에서 기동·검색·트리·SSE 스모크 중 **OOM Kill `0건`**.

---

## 2. `V8` ~ `V12` 마이그레이션 청사진 (고정 계약)

| 버전 | 파일명 (예정) | 컴포넌트 ID (예정) | 핵심 DDL / 인덱스 | Flyway 실행 모드 |
| --- | --- | --- | --- | --- |
| **`V8`** | `V8__halfvec_hnsw_and_facet_materialized_views.sql` (+ `.sql.conf`) | `CL-PPR-SQL-005` | `idx_papers_peer_reviewed_halfvec_hnsw` (`CONCURRENTLY`), `idx_citation_edges_reverse_top_m` (`CONCURRENTLY`), `mv_paper_facet_stats`, `mv_citation_hub_stats` (각 순수 컬럼 `UNIQUE INDEX`) | `executeInTransaction=false` + `transactional-lock=false` |
| **`V9`** | `V9__enrich_citation_contexts_stance_and_cocitation.sql` | `CL-TRE-SQL-002` | `citation_edges`: `citation_contexts JSONB`, `citation_stance`, `s2_enriched_at` + 체크 제약 | 기본 트랜잭션 |
| **`V10`** | `V10__add_diff_lens_and_author_trajectory.sql` | `CL-LNS-SQL-002` | `lens_comparisons` (`comparison_hash UNIQUE`), `author_trajectories` | 기본 트랜잭션 |
| **`V11`** | `V11__add_outbox_traceparent_job_events_dlq_audit.sql` | `CL-JOB-SQL-002` | `analysis_jobs.fencing_token`, `outbox_events.{traceparent,tracestate}`, `analysis_job_events`, `analysis_job_dlq`, `admin_audit_logs` | 기본 트랜잭션 |
| **`V12`** | `V12__add_workspaces_screening_and_watchlist.sql` | `CL-SHR-SQL-001` | `research_workspaces` (`write_token_hash`, `share_slug UNIQUE`), `workspace_papers`, `paper_watchlist` | 기본 트랜잭션 |

---

## 3. 신규 REST API 계약 동결 매트릭스 (`v2.1` ~ `v2.6`)

| 엔드포인트 | 메서드 | 인증 / 권한 | Rate Limit (IP) | 주요 응답 / 오류 | 멱등성 |
| --- | --- | --- | --- | --- | --- |
| `/api/v1/admin/views/refresh` | `POST` | `X-Admin-Api-Key` (`ADMIN`) | 관리 전용 | `200`, `401/403`, `409` (락 경합) | Advisory Lock |
| `/api/v1/papers/{id}/related-works` | `GET` | 공개 | 일반 | `200`, `404` | Read-Only (캐시 30m) |
| `/api/v1/papers/{id}/retraction-impact` | `GET` | 공개 | 일반 | `200`, `404` | Read-Only |
| `/api/v1/lenses/compare` | `POST` | 공개 | 종합 시 `10/min` | `200`, `422` (`RETRACTED`), `429` | 버전 포함 SHA-256 |
| `/api/v1/authors/{authorId}/trajectory` | `GET` / `POST .../jobs` | 공개 | 생성 `10/min` | `200`/`204`, `200` (동기 검증 완료·지문 캐시), `422`, `429` | Author+버전 Unique |
| `/api/v1/papers/import` | `POST` | 공개 | **`5/min`** | `200`/`201`, `400/422` (SSRF), `429` | 외부 ID Upsert |
| `/api/v1/jobs/{jobId}/stream` | `GET` (SSE) | 공개 | 동시 50/20 | `200 text/event-stream`, `503` | `Last-Event-ID` |
| `/api/v1/admin/jobs/dlq` | `GET` | `X-Admin-Api-Key` (`ADMIN`) | 관리 전용 | `200`, `401/403` | Read-Only |
| `/api/v1/admin/jobs/dlq/{id}/retry` | `POST` | `X-Admin-Api-Key` (`ADMIN`) | 관리 전용 | `202`, `404`, `409` (기재처리) | 상태 전이 가드 |
| `/api/v1/admin/jobs/dlq/retry-batch` | `POST` | `X-Admin-Api-Key` (`ADMIN`) | 관리 전용 | `202` (`<= 20건`), `400`, `401/403` | 항목별 원자 전이 |
| `/api/v1/workspaces` · `/workspaces/{id}/...` | `POST`/`PATCH`/`DELETE` | `X-Workspace-Token` | 일반 | `200`/`201`, `401/403`, `422` (한도) | 토큰 해시 검증 |
| `/api/v1/workspaces/shared/{shareSlug}` | `GET` | 공개 (읽기 전용) | 일반 | `200`, `404` | Read-Only |

---

## 4. 매 구현 턴 빠른 판단 체크리스트 (Tie-Breaker)
- [ ] `SET LOCAL ...` 쿼리는 반드시 `@Transactional(readOnly = true)` 메서드 안에 있는가? (외부 HTTP는 밖으로!)
- [ ] `CREATE INDEX CONCURRENTLY` 스크립트에 `.sql.conf` (`executeInTransaction=false`)가 있고 `BEGIN/COMMIT`이 없는가?
- [ ] 기존 임계 파일(`JdbcAnalysisJobOutboxAdapter`, `JdbcPaperLensAdapter`, `App.tsx`)에 붙이지 않고 신규 파일로 분리했는가?
- [ ] 외부 URL을 받는 모든 경로가 `SsrfSafeUrlValidator` + 리다이렉트 차단 + 크기 상한을 통과하는가?
- [ ] Prometheus 태그에 `paperId`/`jobId`/`clientIp` 같은 고카디널리티 값이 섞이지 않았는가?
- [ ] `prod-free` 모드에서 유휴 시 DB/Redis 폴링 호출이 정확히 `0건`인가?
