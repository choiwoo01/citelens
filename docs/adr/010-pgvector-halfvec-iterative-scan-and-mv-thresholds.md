# ADR-010: `pgvector 1.0` `halfvec(768)` · `iterative_scan=relaxed_order` · `FORWARD Top-M` · Materialized View 채택 및 500K 전환 임계점

- **상태:** Accepted
- **작성일:** `2026-12-24`
- **적용 버전:** `v2.1 (Stage 2)`
- **관련 요구사항:** `FR-101`, `FR-104`, `FR-301`, `NFR-01`, `NFR-02`, `NFR-08`
- **근거 실험:** [`EXP-08` 500K 실데이터 리포트](../benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md)

---

## 1. 배경 및 문제 상황 (Context)
- `v2.0` (`2,000편`, [`ADR-009`](009-pgvector-rrf-hybrid-search-and-cloudrun-sizing.md))에서는 `float32 vector(768)` HNSW로 충분히 동작했지만, `500,000`편 실데이터(`476,654` 동료심사 논문, `1,665,759` 내부 간선) 스케일업에서 4가지 병목이 발생한다.
  1. `float32 vector(768)` HNSW 인덱스가 **`1,829.86 MB`**로 `ADR-009` `1.5 GiB` 상한 및 `maintenance_work_mem=1GB`를 초과해 빌드 시 메모리 스필(`284,925` 튜플 시점 `NOTICE`, `195.03s`).
  2. `pgvector 1.0.0` 기본값 `hnsw.iterative_scan=strict_order` / 미설정(`off`) 시 저선택도 필터(`fwci >= 50`, `2.85%`)에서 **`1/10`건(`Recall 0.10`)**만 반환되는 오버필터링 결손.
  3. `FORWARD` 3홉 인용 트리가 `idx_citation_edges_reverse_covering`에 `base_edge_score DESC`가 없어 최대 허브(`in-degree=3,150`)에서 `Sort` 발생(`shared hit=9,552`).
  4. `500K` 실시간 패싯 `GROUP BY`가 **`199.179 ms`**로 `ADR-006` `200ms` 임계선에 도달.

## 2. 검토한 대안 (Considered Options)
1. **대안 A (채택): `halfvec(768)` Partial HNSW + `@Transactional(readOnly=true)` 내 `relaxed_order` + `idx_citation_edges_reverse_top_m` + `Materialized View` (`CONCURRENTLY` + Advisory Lock)**
   - Flyway 10 비-트랜잭션(`transactional-lock: false` + `V8__*.sql.conf` `executeInTransaction=false`)으로 무중단 컷오버하고 구 `float32` 인덱스는 즉시 제거해 이중 RAM 점유를 방지한다.
2. **대안 B (기각): `bit(768)` Binary Quantization + `rerank 300` 기본 채택**
   - 크기는 `177.64 MB`로 `-90.3%` 축소되지만, `EXP-08`에서 `Recall@10`이 `0.14` (`100K`) / `0.04` (`500K`)로 붕괴하고 지연도 `16.635 ms`로 악화됨(희소/고첨도 벡터 분포에서 부호 손실).
3. **대안 C (보류): 즉시 Qdrant / OpenSearch / Neo4j 분리**
   - `500K` 단일 PostgreSQL 16에서 `halfvec` **`2.573ms`**, FTS **`14.883ms`**, MV **`0.131ms`**, `FORWARD` 3홉 **`19.925ms`**를 달성했으므로 아직 분산 저장소 도입 정량 근거가 없다.

## 3. 결정 사항 및 근거 (Decision)
- **`V8` (`CL-PPR-SQL-005`):**
  - `idx_papers_peer_reviewed_halfvec_hnsw` (`915.02 MB`, `-50.0%`, `70.79s` = `2.76×` 단축, `maintenance_work_mem=1GB` 내 **스필 0건**).
  - `idx_citation_edges_reverse_top_m` (`722.5 ms` 빌드, `FORWARD` 3홉 `29.116 → 19.925 ms`, **`shared hit 9,552 → 332` `-96.5%`**, `Heap Fetches: 0`).
  - `mv_paper_facet_stats` (`0.131 ms`, **`1,520×`** vs live `199.179 ms`, `REFRESH CONCURRENTLY 392.8 ms`), `mv_citation_hub_stats` (`3,903.1 ms`).
- **`JdbcPaperVectorSearchAdapter` (`CL-PPR-AOU-003`):** `@Transactional(readOnly = true)` + `SET LOCAL hnsw.iterative_scan = relaxed_order` + `SET LOCAL hnsw.max_scan_tuples = 20000` (`fwci >= 50`에서 `1/10 → 10/10`, `Recall 0.10 → 0.90`).
- **MV 리프레시 수직 슬라이스 (`CL-PPR-PIN-003`, `POU-004`, `AOU-005`, `APP-003`, `AIN-004`):** 단일 JDBC 커넥션 `pg_try_advisory_lock(hashtext('citelens_mv_refresh'))`로 동시 리프레시 경합 시 즉시 **`409 Conflict`** 반환.

## 4. 결과 및 트레이드오프 (Consequences & Trade-offs)
- **기대 효과 (Pros):** 단일 PostgreSQL 16 + `4 GiB` RAM 예산 내에서 500K 논문 검색·그래프·패싯 모두 `20ms` 이하 확보, 오버필터링 결손 해소, 무중단 Flyway 컷오버 검증.
- **감수하는 한계/비용 (Cons & Risks):**
  - `MV` 패싯은 배치/관리자 API(`POST /api/v1/admin/views/refresh`) 주기만큼 최종 일관성(Eventual Consistency)을 허용한다.
  - `halfvec(768)` 기본 `ef_search=40`에서는 `476K` 규모에서 Recall이 `0.55~0.60`까지 낮아질 수 있어(`ef_search=200` 시 `0.79` / `3.951ms`), 고정밀 질의 시 세션 `ef_search` 상향 조정이 필요하다.
  - `bit(768)`는 밀집 실제 임베딩(`Gemini Embedding 2`) 기반 `Recall@10` 재측정 전까지 비활성화한다.

## 5. 보정된 전환 임계점 (Calibrated Evolution Thresholds)
- **실제 밀집 임베딩 `bit(768)` 재평가:** 동료심사 임베딩이 **100만 편 이상**이 되어 `halfvec(768)` 인덱스가 `2.0 GiB`를 초과할 때, 실제 `Gemini Embedding 2` 벡터로 `bit(768) + rerank 500`의 `Recall@10 >= 0.92` 달성 여부를 재검증.
- **전용 벡터 DB (Qdrant/OpenSearch) 분리:** `halfvec(768)` + `ef_search=200` 적용 후에도 벡터 검색 **`p95 > 100 ms`**가 지속되거나 동시 HNSW 메모리 예산이 **`shared_buffers`의 2배(`>= 2 GiB`)**를 상회할 때.
- **검색 엔진 (OpenSearch) 분리:** `500K` FTS `14.883 ms` 및 MV `0.131 ms` 기준 **200만 편 이상** 또는 다국어 BM25/퍼지 랭킹 요구로 `p95 > 200 ms` 지속 시.
- **그래프 DB (Neo4j) 분리:** `1,665,759` 간선 / 최대 허브 `3,150`에서 3홉 **`19.925 ms`** 달성 → **1,000만 간선 이상** 또는 4홉+ 가변 최단경로 요구로 `p95 > 500 ms` 지속 시.
