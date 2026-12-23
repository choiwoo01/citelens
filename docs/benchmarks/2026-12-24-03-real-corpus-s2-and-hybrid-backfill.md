# 2026-12-24 (03) — 실제 AI 논문 60편+1홉 적재 · Semantic Scholar 보강 · `pgvector` 임베딩 백필 실측

- **측정 일시:** `2026-12-24` (KST)
- **실행 환경:** `citelens-api` (`-Xms256m -Xmx640m`, `cpus: 2.0`, `memory: 1024m`) + `pgvector/pgvector:pg16` + `redis:7-alpine` + Live `OpenAlex` / `Semantic Scholar` (`S2_API_KEY` 활성) / `DBLP` / `Europe PMC` / `Gemini Embedding 2` (`768d`)

---

## 1. 4개 분야 60편 시드 + 1홉(`max-refs=5`) 실데이터 적재 결과

| 도메인 | 시드 수 | 처리 / Upsert | Upsert 간선 | 소요 시간 (ms) |
| --- | --- | --- | --- | --- |
| `llm_rag_agent` | 15 | 90 / 90 | 203 | `76,676` |
| `vision_diffusion` | 15 | 90 / 90 | 389 | `76,704` |
| `graph_ir` | 15 | 90 / 90 | 317 | `86,862` |
| `ml_systems` | 15 | 90 / 90 | 422 | `69,939` |
| **합계 (중복 병합 후 실DB)** | **60** | **고유 `333편`** | **고유 `1,256건`** | **총 `5m 10s`** |

### 신뢰 등급 분포 (`review_status`) & 다중 소스 ID (`paper_external_ids`)

| `review_status` | 편수 | 비중 | `id_type` | 건수 | 비중 (333편 기준) |
| --- | --- | --- | --- | --- | --- |
| `VERIFIED_HIGH` | 210 | 63.1% | `OPENALEX` | 333 | 100.0% |
| `PREPRINT` (기본 숨김) | 66 | 19.8% | **`S2` (Semantic Scholar)** | **218** | **65.5%** |
| `PEER_REVIEWED` | 57 | 17.1% | `DOI` | 198 | 59.5% |
| | | | `ARXIV` | 106 | 31.8% |
| | | | `PMID` / `PMCID` | 1 / 1 | 0.3% |

- `S2_API_KEY` 적용 후 4개 배치 중 3개 정상 보강(1개 청크 `TooManyRequests` 무중단 스킵), `DBLP` `UnknownContentTypeException` `0건`(일부 DOI upstream `500` 무중단 스킵).

---

## 2. `gemini-embedding-2` (768d) 실논문 임베딩 백필 (`POST /api/v1/admin/embeddings/backfill`)

| 배치 | `scanned` | `embedded` | `failed` | `remaining` | 소요 (ms) |
| --- | --- | --- | --- | --- | --- |
| 1 | 50 | 50 | 0 | 283 | `21,504` |
| 2 | 50 | 50 | 0 | 233 | `21,531` |
| 3 | 50 | 50 | 0 | 183 | `21,202` |
| 4 | 50 | 50 | 0 | 133 | `20,460` |
| 5 | 50 | 50 | 0 | 83 | `21,088` |
| 6 | 50 | 50 | 0 | 33 | `21,061` |
| 7 | 33 | 33 | 0 | **0** | `12,771` |
| **합계** | **333** | **333 (100%)** | **0** | **0** | **총 `2m 20s`** |

---

## 3. 실데이터 `LEXICAL` vs `HYBRID_RRF` 검색 비교 (`CS_AI`, 동료심사 ON, `limit=5`)

| 자연어 질의 | `LEXICAL` 건수 (지연) | `HYBRID_RRF` 건수 (지연) | 상위 반환 논문 (실제 적재 데이터) |
| --- | --- | --- | --- |
| `sub-quadratic linear time sequence modeling` | **`0건`** (`29.7 ms`) | **`5건`** (`487.5 ms`) | `FlashAttention`, `Blockwise Parallel Decoding`, `Prediction with a short memory`, `FlashAttention-2`, `Speculative Decoding` |
| `preventing hallucination via retrieval grounding` | **`1건`** (`6.4 ms`) | **`5건`** (`369.5 ms`) | `Retrieval Augmentation Reduces Hallucination`, `Corrective RAG`, `Self-RAG`, `REALM`, `HyDE` |
| `memory efficient GPU attention serving` | **`2건`** (`6.2 ms`) | **`5건`** (`378.4 ms`) | `PagedAttention`, `FlashAttention`, `FlashAttention-2`, `GQA`, `Ring Attention` |

- `HYBRID_RRF` 지연(`370~488 ms`)은 실시간 질의 임베딩(`Gemini Embedding 2` HTTP 호출) 시간이 대부분을 차지하며, DB 커넥션 점유 없이 트랜잭션 외부에서 안전하게 처리됨.
