# ADR-009: 단일 PostgreSQL `pgvector` Partial HNSW + RRF 하이브리드 검색 및 Cloud Run 사이징 결정

- **상태:** `Accepted` (`2026-12-24`, `Stage D / v2.0`)
- **관련 요구사항:** `FR-101`, `NFR-01`, `NFR-02`, `NFR-05`, `NFR-06`
- **근거 실험:** [`EXP-07`, `EXP-04` 리포트](../benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md)

---

## 1. 배경 (Context)
- `tsvector` + `pg_trgm` 기반 어휘 검색(`EXP-01`, `EXP-01B`)은 정확한 키워드 일치에는 매우 빠르나(`0.322 ms`), 연구자의 개념적 표현과 논문 본문 용어가 다른 **어휘 불일치(Vocabulary Mismatch)** 질의에서는 `Recall@10 = 0.000`으로 검색에 실패한다.
- 동시에 `v2.0` 배포를 위해 WSL2(`cpus: 2.0, mem_limit: 1024m, -Xmx640m`)와 동등한 조건의 Cloud Run 컨테이너 사이징(`HikariCP`, Virtual Threads, `containerConcurrency`, `minScale`)을 실측 수치로 확정해야 했다.

## 2. 검토한 대안 (Options Considered)
1. **하이브리드 의미 검색:**
   - **대안 A (채택):** 기존 PostgreSQL 16에 `pgvector` 확장(`pgvector/pgvector:pg16`) + `Gemini Embedding 2` Matryoshka `768차원` L2 정규화 벡터 + **동료심사 전용 Partial HNSW 인덱스**(`m=16, ef_construction=64`) + 순수 Java 21 `k=60` RRF 융합.
   - **대안 B (기각):** Qdrant / Pinecone / Milvus / OpenSearch 등 전용 벡터 검색 엔진 추가 도입 → 단일 모듈러 모놀리스·1인 운영 환경에서 RAM·동기화(이중 쓰기)·운영 복잡도가 과도하게 상승([ADR-001](001-single-postgresql-unified-store.md) 위배).
2. **Cloud Run 콜드스타트 및 동시성:**
   - **대안 A (채택):** `cpu: 2`, `memory: 1Gi`, `-Xms256m -Xmx640m`, `containerConcurrency: 40`, `HIKARI_MAX_POOL_SIZE: 10`, `SPRING_THREADS_VIRTUAL_ENABLED: true`, 기본 `minScale: 0` + `startup-cpu-boost: true` (데모·피크 시 `minScale: 1` 전환).
   - **대안 B (기각):** 기본 `Hikari=2` / 플랫폼 스레드 고정 → `60 VU` 스파이크에서 커넥션 획득 대기(`41.20 ms`)와 `p95`(`10.15 ms`)가 약 2배 악화됨.

## 3. 결정 및 근거 (Decision & Evidence)
- **`EXP-07` 실측 (`pgvector/pgvector:pg16`, `2,000편`, 어휘 불일치 `8` 질의 × 정답 `5`편):**
  - `Recall@10`: **`0.000 → 1.000`** / `MRR@10`: **`0.000 → 1.000`** / 적중률: **`0/8 → 8/8`**
  - `random_page_cost=4.0 → 1.1` 정합화(SSD/NVMe, `docker-compose.yml` 일치)만으로 플래너 힌트 없이 **`Index Scan using idx_papers_peer_reviewed_embedding_hnsw`** 자연 선택: `shared hit 4,629 → 534` (**-88.5%**), 실행 시간 **`3.304 → 0.331 ms` (9.98×)**.
  - 외부 임베딩 호출(`GeminiEmbeddingAdapter`)을 `@Transactional` 밖에서 실행하고 `429`/타임아웃/키 공백 시 `LEXICAL_FALLBACK`으로 무중단 강등(`NFR-05`).
- **`EXP-04` 실측 (Docker Compose `cpus: 2.0, mem_limit: 1024m, -Xmx640m`, `k6` `15→30→60 VUs`, `Swap: 0B`):**
  - 콜드스타트 3회: `5.363 s / 5.392 s / 5.587 s` (중앙값 **`5.392 s`**, 최대 `5.587 s`).
  - `Hikari=2, VirtualThreads=false` → **`Hikari=10, VirtualThreads=true`**:
    - `http_req_duration p95`: **`10.15 ms → 5.20 ms` (-48.8%)**
    - `p90`: **`7.71 ms → 4.72 ms` (-38.8%)**
    - `hikaricp_connections_acquire_seconds_max`: **`41.20 ms → 17.37 ms` (-57.8%)**
    - TPS: `498.40 → 507.48 req/s`, 에러율 `0.00%`.

## 4. 전환 임계점 (Re-evaluation Triggers)
- **전용 벡터 DB(Qdrant/OpenSearch) 분리 검토 임계점:**
  1. 동료심사 임베딩 코퍼스가 **50만 편 이상**으로 증가하거나,
  2. HNSW 인덱스 상주 메모리가 **PostgreSQL `shared_buffers`/RAM 상한(예: 1.5 GiB)**을 초과해 디스크 I/O가 급증하거나,
  3. 벡터 검색 `p95` 지연이 **`200 ms`**를 상회할 경우.
- **Cloud Run `minScale: 1` 전환 기준:** 사용자 대면 데모 또는 P95 콜드스타트 SLA `< 1.0 s`가 요구될 때.

## 5. 500K `EXP-08` 실측 보정 (`2026-12-24`)
- `476,654` 동료심사 논문에서 `float32 vector(768)` HNSW는 **`1,829.86 MB`**(`195.03s`, `284,925` 튜플 시점 `maintenance_work_mem=1GB` 스필)로 본 문서의 `1.5 GiB` 임계점을 실제로 초과함.
- [`ADR-010`](010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md)에 따라 **`halfvec(768)`**(`915.02 MB`, `-50.0%`, `70.79s`, 스필 0건, `p95=3.632ms`) + **`relaxed_order`**(`fwci >= 50` `1/10 → 10/10`)로 컷오버해 전용 벡터 DB 분리 임계점을 **`halfvec` `>= 2 GiB` / `ef_search=200` `p95 > 100ms`**로 보정함([`EXP-08` 리포트](../benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md)).
