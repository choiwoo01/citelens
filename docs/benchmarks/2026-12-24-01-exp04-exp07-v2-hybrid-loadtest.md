# `EXP-07` & `EXP-04` 벤치마크 리포트 — `pgvector` RRF 하이브리드 검색 · `k6` 동시성 · 콜드스타트 (`Stage D / v2.0`)

- **측정 일시:** `2026-12-24`
- **실행 환경:** WSL2 Linux (`Mem: 15Gi`, **`Swap: 0B`** 전·후 동일 확인), Docker Engine
- **컨테이너 스펙 (고정):**
  - `citelens-postgres` (`pgvector/pgvector:pg16`, `pgvector 1.0.0`): `cpus: 2.0`, `mem_limit: 1536m`, `shared_buffers=384MB`, `random_page_cost=1.1`
  - `citelens-redis` (`redis:7-alpine`): `cpus: 0.5`, `mem_limit: 256m`, `maxmemory 192mb`
  - `citelens-api` (`eclipse-temurin:21-jre-alpine`, 단일 `app.jar`): `cpus: 2.0`, `mem_limit: 1024m`, `JAVA_TOOL_OPTIONS=-Xms256m -Xmx640m`
  - `citelens-k6` (`grafana/k6:0.54.0`, 별도 `loadtest` 프로필): `cpus: 1.0`, `mem_limit: 512m`

---

## 1. `EXP-07` — `pgvector` Partial HNSW + `tsvector` RRF 하이브리드 검색

- **데이터셋:** `2,000`편 (`VERIFIED_HIGH`/`PEER_REVIEWED` `1,500`편 + `PREPRINT`/`RETRACTED` `500`편, 어휘 불일치 `8`개 질의 × 정답 `5`편 = `40`편 + 직교 방해 벡터 `1,460`편), `768`차원 L2 정규화 (`Gemini Embedding 2` Matryoshka 스펙, WireMock 스텁)
- **실행 테스트:** `PaperHybridSearchAndExp07IntegrationTest` (`MockMvc` 경유, 워밍업 1회 제외 3회 반복)

### 1.1 검색 품질 및 지연 Before → After
| 지표 | Before (`tsvector` 단독, `hybrid=false`) | After (`pgvector` HNSW + `tsvector` RRF, `hybrid=true`) | 변화 |
| --- | --- | --- | --- |
| **`Recall@10`** | `0.000` | **`1.000`** | **`+1.000`** |
| **`MRR@10`** | `0.000` | **`1.000`** | **`+1.000`** |
| **어휘 불일치 적중률** | `0 / 8 (0.0%)` | **`8 / 8 (100.0%)`** | **`+100%p`** |
| **프리프린트/철회 누출** | `0건` | **`0건`** (Partial HNSW + `review_status` 필터) | 무결성 유지 |
| `p50` / `p95` 지연 | `6.34 ms` / `8.02 ms` | `11.40 ms` / `14.23 ms` | `+6.21 ms` (임베딩 스텁+이중 조회 포함, 목표 `200ms` 크게 하회) |

- **원문 콘솔 출력 발췌:**
  ```text
  [EXP-07] rows=2000 queries=8 | BEFORE(tsvector): Recall@10=0.000 MRR@10=0.000 hit=0/8 p50=6.34ms p95=8.02ms | AFTER(HNSW+RRF): Recall@10=1.000 MRR@10=1.000 hit=8/8 p50=11.40ms p95=14.23ms
  ```
- **장애 주입 검증:** WireMock `429` 응답 주입 시 `GET /api/v1/papers?hybrid=true`가 **`200 OK` + `searchMode: "LEXICAL_FALLBACK"`**으로 무중단 강등됨을 확인.

### 1.2 PostgreSQL 16 `EXPLAIN (ANALYZE, BUFFERS)` — `random_page_cost` 정합화 효과
> **트러블슈팅 인사이트:** 초기 테스트(`AbstractIntegrationTest`)는 PostgreSQL 기본값 `random_page_cost=4.0`(HDD 기준)을 사용해 `vector(768)` TOAST 컬럼에 대해 `Seq Scan`을 선택(`shared hit=4,629`, `3.304 ms`)했다. `docker-compose.yml`과 동일한 SSD 기준 **`random_page_cost=1.1`**로 맞춘 결과, **플래너 힌트 0건**으로 Partial HNSW 인덱스를 자연 선택했다.

| 지표 | `random_page_cost=4.0` (`Seq Scan`) | `random_page_cost=1.1` (**`Partial HNSW`**) | 개선율 |
| --- | --- | --- | --- |
| 실행 계획 노드 | `Seq Scan on papers` + `top-N heapsort` | **`Index Scan using idx_papers_peer_reviewed_embedding_hnsw`** | 자연 선택 |
| **`Buffers: shared hit`** | `4,629` | **`534`** | **`-88.5%`** |
| **`Execution Time`** | `3.304 ms` | **`0.331 ms`** | **`9.98×` 빠름** |

- **After 실행계획 원문 발췌:**
  ```text
  Limit  (cost=132.21..154.48 rows=50 width=43) (actual time=0.102..0.319 rows=50 loops=1)
    Buffers: shared hit=534
    ->  Index Scan using idx_papers_peer_reviewed_embedding_hnsw on papers  (cost=132.21..800.45 rows=1500 width=43) (actual time=0.102..0.315 rows=50 loops=1)
          Order By: (embedding <=> '[0.25,0.25,...]'::vector)
          Filter: ((domain_profile)::text = 'CS_AI'::text)
          Buffers: shared hit=534
  Planning Time: 0.138 ms
  Execution Time: 0.331 ms
  ```

---

## 2. `EXP-04` — Docker Compose 콜드스타트 & `k6` 동시성 Ramp-up / Spike

- **시드 데이터셋:** [`benchmarks/seed/load_benchmark_seed.sql`](../../benchmarks/seed/load_benchmark_seed.sql) (`10,000`편, 허브 `id=1` 120개 1홉 + 100개 2홉 간선, `1,351`편 768차원 벡터)
- **부하 시나리오:** [`benchmarks/k6/exp04_concurrency_rampup.js`](../../benchmarks/k6/exp04_concurrency_rampup.js) (`0→15 VUs 10s → 30 VUs 15s → 60 VUs Spike 15s → 0 VUs 5s`, 검색 `50%` + 의존성 트리 `30%` + 필터 Dry-Run `20%`)
- **외부 API 격리:** 테스트 전용 오버라이드(`exp04-override.yml`)로 외부 API 키를 공백 처리해 Gemini 쿼터 소비 `0` 및 규칙 기반 폴백 + 로컬 DB/Redis 순수 처리량 측정.

### 2.1 콜드스타트 실측 (컨테이너 재시작 → `/actuator/health/readiness` `UP`)
| Run | 소요 시간 (초) | 비고 |
| --- | --- | --- |
| Run 1 | `5.363 s` | `cpus: 2.0, mem_limit: 1024m, -Xms256m -Xmx640m` |
| Run 2 | `5.392 s` | Hibernate/Flyway `V1~V6`/Redis/OTel 초기화 포함 |
| Run 3 | `5.587 s` | 동일 조건 연속 3회 |
| **중앙값 / 최대** | **`5.392 s` / `5.587 s`** | Cloud Run `minScale: 0` 콜드스타트 기준선 |

### 2.2 동시성 Before → After (`k6` + `/actuator/prometheus`)
| 지표 | Before (`Hikari=2, VirtualThreads=false`) | After (`Hikari=10, VirtualThreads=true`) | 변화 |
| --- | --- | --- | --- |
| 총 요청 / 처리량 (TPS) | `22,446` (`498.40 req/s`) | **`22,840` (`507.48 req/s`)** | **`+1.8%`** |
| 에러율 (`http_req_failed`) | `0.00%` (`0/22,446`) | **`0.00%` (`0/22,840`)** | 유지 (`0%`) |
| `http_req_duration avg` | `4.09 ms` | **`3.11 ms`** | **`-24.0%`** |
| `http_req_duration p90` | `7.71 ms` | **`4.72 ms`** | **`-38.8%`** |
| **`http_req_duration p95`** | **`10.15 ms`** | **`5.20 ms`** | **`-48.8%`** |
| `http_req_duration max` | `122.77 ms` | **`110.84 ms`** | **`-9.7%`** |
| **`hikaricp_connections_acquire_seconds_max`** | **`41.20 ms`** | **`17.37 ms`** | **`-57.8%`** |
| `hikaricp_connections_timeout_total` | `0.0` | `0.0` | 타임아웃 없음 |
| JVM Heap (`Eden + Survivor + Tenured`) | `~103.6 MB` | `~72.6 MB` | `-Xmx640m` 대비 여유 충분 |
| 측정 전/후 **`Swap`** (`free -h`) | `0B` → `0B` | `0B` → `0B` | **스왑 왜곡 없음** |
