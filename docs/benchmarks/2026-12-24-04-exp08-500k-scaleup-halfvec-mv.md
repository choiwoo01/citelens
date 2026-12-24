# [Benchmark Report] 2026-12-24-04 `EXP-08` 500K 실데이터 스케일업 · `halfvec(768)` · `iterative_scan` · Materialized View

- **측정일:** `2026-12-24`
- **실험 ID / 대상 버전:** `EXP-08` | **`CiteLens v2.1 (Stage 2)`**
- **검증 대상 SLO / 설계 마진:** `FR-104`, `NFR-08`, `M-01`, `M-02`, [`ADR-010`](../adr/010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md)
- **원시 결과 파일 (gitignored):** `data/exp08-results.json`, `data/exp08-supplement.json`

---

## 1. 실행 환경 · 컨테이너 · 메모리 스펙

| 항목 | 설정 / 측정 값 | 비고 |
| --- | --- | --- |
| 호스트 | WSL2 Ubuntu, `15 GiB RAM / 8 vCPU`, 여유 디스크 `950 GiB` | |
| Docker Compose `profile` | `app` 단독 (`citelens-postgres` 단일 컨테이너) | `loadtest`/`observability` 분리 |
| PostgreSQL 이미지 | `pgvector/pgvector:1.0.0-pg16-trixie` (`glibc 2.41`) | `vector 1.0.0` 기본값 `strict_order` |
| 컨테이너 상한 | `cpus: 2.0`, `mem_limit: 4g`, `shm_size: 2gb` | `/dev/shm` `2.0G` (`1.1M` 사용) |
| PG 메모리 파라미터 | `shared_buffers=1GB`, `maintenance_work_mem=512MB` (HNSW 비교 빌드 시 세션 `1GB` 고정) | `dynamic_shared_memory_type=posix` |
| `free -h` (시작 전) | `used 2.8Gi / available 12Gi / Swap 3.0Gi` | 직전 DuckDB 28샤드 정렬의 유휴 잔여 스왑 |
| `free -h` (종료 후) | `used 2.8Gi / available 12Gi / Swap 2.9Gi` | `citelens-postgres`: `2.913GiB / 4GiB (72.83%)` |
| `/proc/vmstat` 델타 | `pswpin_delta = 191,248`, `pswpout_delta = 178,936` | HNSW `float32` 빌드 피크(`3.556GiB/4GiB`) 중 스왑 I/O 발생을 투명하게 기록 |

> [!NOTE]
> **데이터 출처 투명성:** 논문 제목·초록·저자·인용 관계·`review_status`·`fwci`·`domain_profile`은 **100% 실제 OpenAlex S3 Parquet(`updated_date=2026-10-14`, `part_0000`~`part_0027` 28개 샤드)** 데이터다. 다만 50만 편 전체를 외부 Gemini Embedding API로 임베딩하지 않고 비용·재현성 통제를 위해 **결정론적·고유 토픽 군집 768차원 단위 벡터**(`32 centroids × 64³ = 8,388,608` 고유 조합, `l2_normalize(c0+c1+c2+c3)`)를 PostgreSQL 내부에서 생성(`605.7s`)해 인덱스 메모리·빌드 시간·오버필터링·정확 `Recall@10`을 실측했다.

---

## 2. ETL · `COPY` 적재 및 `M-02` 코퍼스 품질 게이트

| 항목 | 목표 (`M-02`) | 실측 값 | 판정 |
| --- | --- | --- | --- |
| 로컬 Parquet 추출 (`28` 샤드 → `500K`) | 고속 재현 | `130.274s` (동일 5K 기준 원격 스트림 `45.568s → 1.895s`, **24.0×**) | 통과 |
| `COPY` 적재 (`V1..V8` + 7 CSV + `merge_staging.sql`) | 멱등·무오류 | **`205,434 ms` (`3m 25s`)** (`~31,732 total rows/s`) | 통과 |
| 총 논문 수 (`papers_total`) | `500,000` | **`500,000`** (`db_size 6,713 MB`, `heap 1,241 MB`, `indexes 2,003 MB`) | 통과 |
| 동료심사 비중 | `>= 55%` | **`476,654` (`95.33%`)** (`VERIFIED_HIGH 466,509`, `PEER_REVIEWED 10,145`) | 통과 |
| 미심사 / 철회 논문 | 분포 실재 | `PREPRINT 23,061 (4.61%)`, `RETRACTED 285 (0.06%)` | 통과 |
| 저자 / 저자-논문 / 외부 ID | 실데이터 | `1,288,947` / `2,067,453` / `993,362` | 통과 |
| 내부 인용 간선 (`citation_edges`) | `>= 1,500,000` | **`1,665,759`** (`total size 374 MB`) | 통과 |
| 고아 간선 (`orphan_edges`) | `0` | **`0`** | 통과 |
| 최대 피인용 허브 (`max_in_degree`) | `>= 500` | **`3,150`** (`in-degree >= 500` 허브 **`28개`**) | 통과 |
| 분야 분포 | 다분야 | `BIOMED_HEALTH 227,226`, `GENERAL 190,890`, `CS_AI 81,884` | 통과 |
| Neon Free 데모 서브셋 (`export_demo_subset.sh`) | `< 1,024 MiB` | 압축 **`1.01 MiB`**, 복원 추정 **`14.31 MiB`** (`citelens` 333편) | 통과 |

---

## 3. 5구간 스케일 곡선 (`10K → 50K → 100K → 250K → 500K`)

| 논문 수 | `table_mb` | Partial FTS (`ms`) | B-Tree 복합 (`ms`) | 실시간 `GROUP BY` (`ms`) | `mv_paper_facet_stats` (`ms`) | 실시간 대비 MV 배속 |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `10,000` | `10.0` | `0.123` | `2.425` | `4.018` | `0.104` | `38.6×` |
| `50,000` | `51.5` | `0.406` | `12.683` | `20.842` | `0.116` | `179.7×` |
| `100,000` | `99.5` | `0.642` | `13.186` | `43.658` | `0.122` | `357.9×` |
| `250,000` | `249.0` | `1.577` | `34.241` | `49.029` | `0.190` | `258.0×` |
| **`500,000`** | **`1,241.21`** | **`14.883`** | **`58.843`** | **`199.179`** | **`0.131`** | **`1,520.5×`** |

- **`500K` Materialized View `REFRESH CONCURRENTLY` 비용:**
  - `mv_paper_facet_stats` (`1,696` rows, `144 kB` heap / `112 kB` idx): **`392.8 ms`**
  - `mv_citation_hub_stats` (`357,024` rows, `21 MB` heap / `10 MB` idx): **`3,903.1 ms`**
- **핵심 인사이트:** 실시간 패싯 `GROUP BY`는 `500K`에서 **`199.179 ms`**(`shared hit=25,071 read=133,834`)로 `ADR-006`의 `200ms` 임계선에 정확히 도달했다. 반면 `mv_paper_facet_stats` 조회는 **`0.131 ms`**(`shared hit=18`)로 규모와 무관하게 일정하다.

---

## 4. `FORWARD` 3홉 인용 트리 Before → After (`idx_citation_edges_reverse_top_m`)

| 시나리오 (`hub_paper_id=42813`, `in-degree=3,150`) | 실행 시간 (`ms`) | `shared hit` | `Sort` 노드 | 비고 |
| --- | ---: | ---: | --- | --- |
| **Before** (`idx_citation_edges_reverse_top_m` 제거) | `29.116` | `9,552` | **`true`** (`top-N heapsort`) | `idx_citation_edges_reverse_covering` 전체 스캔 후 정렬 |
| **After** (`V8` `idx_citation_edges_reverse_top_m`, 빌드 `722.5 ms`) | **`19.925` (`-31.6%`)** | **`332` (`-96.5%`)** | **`false`** | **`Index Only Scan`, `Heap Fetches: 0`** |
| 참고: `BACKWARD` 3홉 (`seed_citing_id=489647`) | `11.173` | `200` | `false` | `Index Only Scan`, `Heap Fetches: 0` |

---

## 5. `pgvector 1.0.0` 3종 양자화 비교 (`100K` & `500K`, `maintenance_work_mem=1GB`)

### 5-1. `100K` 슬라이스 (정확 순차 스캔 평균 **`343.1 ms`**)

| 인덱스 방식 | 크기 (`MB`) | 빌드 (`s`) | `Recall@10` 평균 (최소) | 평균 / `p95` (`ms`) | `shared hit` | pgvector `NOTICE` |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| `vector(768)` (`float32`) | `390.63` | `35.44` | `0.82` (`0.0`) | `2.645 / 4.071` | `1,361` | 없음 |
| **`halfvec(768)` (`float16`)** | **`195.32` (`-50.0%`)** | **`28.04`** | **`0.85` (`0.5`)** | **`2.413 / 2.747`** | **`709`** | 없음 |
| `bit(768)` BQ + `rerank 300` | `37.98` (`-90.3%`) | `15.99` | `0.14` (`0.0`) | `13.874 / 20.983` | `7,672` | 없음 |

### 5-2. `500K` 전체 (`476,654` 동료심사 논문, 정확 순차 스캔 평균 **`1,379.5 ms`**)

| 인덱스 방식 | 크기 (`MB`) | 빌드 (`s`) | `Recall@10` 평균 (기본 `ef=40`) | 평균 / `p95` (`ms`) | `shared hit` | pgvector `NOTICE` |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| `vector(768)` (`float32`) | `1,829.86` | `195.03` | `0.42` | `2.104 / 2.912` | `1,081` | **`graph no longer fits into maintenance_work_mem after 284925 tuples`** |
| **`halfvec(768)` (`float16`)** | **`915.02` (`-50.0%`)** | **`70.79` (`2.76×`)** | **`0.60`** | **`2.573 / 3.632` (`536×` vs exact)** | **`761` (`-29.6%`)** | **없음 (100% RAM 내 빌드)** |
| `bit(768)` BQ + `rerank 300` | `177.64` (`-90.3%`) | `41.12` (`4.74×`) | `0.04` | `16.635 / 28.442` | `26,180` | 없음 |

> **실패/기각 인과 분석 (`bit(768)` BQ):** Binary Quantization은 인덱스를 `177.64 MB`로 90.3% 축소했지만, 24개 신호 차원 + 744개 영평균 가우시안 노이즈 차원 구조에서는 부호화 시 신호가 소실되어 `Recall@10 = 0.04`로 붕괴했다. 실제 `Gemini Embedding 2` 등 밀집 의미 임베딩에서 별도 재검증하기 전까지 프로덕션 기본값은 **`halfvec(768)`**으로 고정한다.

### 5-3. `halfvec(768)` `hnsw.ef_search` 튜닝 곡선 (`476,654`편, 10쿼리)

| `hnsw.ef_search` | `Recall@10` 평균 | 평균 (`ms`) | 최대 (`ms`) | 평균 `shared hit` | 정확 스캔 대비 |
| ---: | ---: | ---: | ---: | ---: | ---: |
| `40` (기본) | `0.55` | `1.587` | `2.281` | `757.4` | `869×` |
| `100` | `0.67` | `2.168` | `3.240` | `1,183.5` | `636×` |
| **`200`** | **`0.79`** | **`3.951`** | **`7.001`** | **`2,154.6`** | **`349×`** |

---

## 6. 오버필터링(`hnsw.iterative_scan`) 검증 (`idx_papers_peer_reviewed_halfvec_hnsw`)

초기 `has_code = true`(`971`건) 조건은 부분 인덱스 `idx_papers_active_has_code`를 선택해 HNSW 오버필터링이 발생하지 않았다. 비인덱스 저선택도 조건으로 전환해 **`Index Scan using idx_papers_peer_reviewed_halfvec_hnsw` 자연 선택**을 확인한 결과(`max_scan_tuples = 20000`):

| 조건 (선택도) | `iterative_scan` 모드 | 반환 건수 | `Recall@10` | 실행 시간 (`ms`) | `shared hit` |
| --- | --- | ---: | ---: | ---: | ---: |
| **`fwci >= 50`** (`13,559`건, `2.85%`) | `off` | **`1 / 10`** | **`0.10`** | `3.335` | `1,142` |
| **`fwci >= 50`** (`13,559`건, `2.85%`) | `strict_order` | `10 / 10` | `0.80` | `8.668` | `3,544` |
| **`fwci >= 50`** (`13,559`건, `2.85%`) | **`relaxed_order`** | **`10 / 10`** | **`0.90`** | `8.887` | `3,574` |
| `fwci >= 30` (`32,326`건, `6.78%`) | `off` → `relaxed_order` | `2 / 10 → 10 / 10` | `0.20 → 0.70` | `3.033 → 6.774` | `1,146 → 2,935` |
| `citation_count >= 500` (`32,668`건, `6.85%`) | `off` → `relaxed_order` | `5 / 10 → 10 / 10` | `0.50 → 0.90` | `3.322 → 5.893` | `1,158 → 2,256` |

---

## 7. `EXPLAIN (ANALYZE, BUFFERS)` 핵심 발췌 (`500K`)

```text
-- [Live GROUP BY @ 500K] Execution Time: 199.179 ms
Finalize GroupAggregate  (cost=166001.46..167391.74 rows=5040 width=55) (actual time=182.474..189.467 rows=1696 loops=1)
  Buffers: shared hit=25071 read=133834
  ->  Parallel Seq Scan on papers  (actual time=4.994..143.955 rows=166667 loops=3)

-- [Materialized View @ 500K] Execution Time: 0.131 ms
Seq Scan on mv_paper_facet_stats  (cost=0.00..34.96 rows=1696 width=51) (actual time=0.006..0.083 rows=1696 loops=1)
  Buffers: shared hit=18

-- [FORWARD 3-hop BEFORE reverse_top_m] Execution Time: 29.116 ms | Buffers: shared hit=9552 read=212
->  Sort  (actual time=6.471..6.472 rows=25 loops=1)
      Sort Key: citation_edges.base_edge_score DESC, citation_edges.citing_paper_id
      ->  Index Scan using idx_citation_edges_reverse_covering on citation_edges (actual time=0.506..6.229 rows=3150 loops=1)

-- [FORWARD 3-hop AFTER reverse_top_m] Execution Time: 19.925 ms | Buffers: shared hit=332 read=201
->  Index Only Scan using idx_citation_edges_reverse_top_m on citation_edges (actual time=0.533..0.535 rows=25 loops=1)
      Index Cond: (cited_paper_id = 42813)
      Heap Fetches: 0

-- [Partial FTS @ 500K] Execution Time: 14.883 ms | Buffers: shared hit=132 read=2908
->  Bitmap Heap Scan on papers (actual time=3.906..14.362 rows=3155 loops=1)
      ->  Bitmap Index Scan on idx_papers_peer_reviewed_fts (actual time=3.696..3.696 rows=3155 loops=1)
```

---

## 8. 인덱스 무결성 · Bloat 위생 (`M-01`)

- **`SELECT COUNT(*) FROM pg_index WHERE NOT indisvalid;` = `0`**
- `VACUUM ANALYZE` 이후 전 테이블 `n_dead_tup = 0`:
  - `papers`: `502,124` live tuples, heap `1,241 MB`, indexes `2,003 MB`
  - `paper_authors`: `2,067,453` live, `103 MB` / `170 MB`
  - `citation_edges`: `1,665,759` live, `108 MB` / `245 MB`
  - `authors`: `1,288,947` live, `153 MB` / `66 MB`
  - `paper_external_ids`: `993,362` live, `77 MB` / `94 MB`
  - `mv_citation_hub_stats`: `357,024` live, `21 MB` / `10 MB`
  - `mv_paper_facet_stats`: `1,696` live, `144 kB` / `112 kB`

## 9. 재현 명령어

```bash
python3 scripts/etl/extract_openalex_s3.py \
  --min-citations 5 --max-refs 0 --order-by-citations \
  --target-papers 500000 --output-dir data/openalex-etl-500k \
  --input-parquet data/openalex-parquet-cache/part_0000.parquet ... part_0027.parquet
scripts/etl/load_postgres_copy.sh --db citelens_scale --input-dir data/openalex-etl-500k
python3 scripts/etl/run_exp08_scaleup.py --db citelens_scale --output data/exp08-results.json
```
