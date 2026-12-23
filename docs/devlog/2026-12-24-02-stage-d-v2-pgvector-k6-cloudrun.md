# 2026-12-24 (02) — `Stage D (v2.0)` 완료: `pgvector` RRF(`EXP-07`) · `k6` 동시성/콜드스타트(`EXP-04`) · Cloud Run 패키징 · 최종 감사

- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 마일스톤:** `Stage D (v2.0)` — 전체 7/7 실험 실측 완료 & 최종 Zero-Trust Stage-Gate Audit
- **관련 요구사항 / ADR:** `FR-101`, `NFR-01`, `NFR-02`, `NFR-05`, `NFR-06`, [`ADR-009`](../adr/009-pgvector-rrf-hybrid-search-and-cloudrun-sizing.md)

---

## 1. 작업 목표
- `pgvector`(`768차원` Matryoshka, `Gemini Embedding 2`) + `tsvector` RRF 하이브리드 검색을 구현하고 **`EXP-07`**을 실측한다.
- Docker Compose `api` 서비스 활성화, Cloud Run Knative 배포 매니페스트(`infra/cloudrun/`), 재현 가능한 `benchmarks/` 패키지(`load_benchmark_seed.sql`, `k6` 4종, `EXPLAIN` 3종)를 완성하고 **`EXP-04`**(콜드스타트 + `k6` Ramp-up/Spike Before → After)를 실측한다.
- 최종 7대 Zero-Trust 감사 후 `README.md` · `EXPERIMENTS_MATRIX.md` · `WORK_DASHBOARD.md`를 마감한다.

---

## 2. 채팅 Q&A 및 의사결정 로그
- **Checkpoint 1 (`827b651`) — `EXP-07` 구현 및 플래너 트러블슈팅:**
  - *가설:* `2,000`편(`1,500`편 동료심사) 환경에서 Partial HNSW 인덱스를 생성하면 PostgreSQL이 자연 선택할 것이다.
  - *관측 (실패):* 초기 테스트에서 **`Seq Scan on papers` (`shared hit=4,629`, `3.304 ms`)**가 선택됨. 원인 확인 결과 `AbstractIntegrationTest`가 PostgreSQL 기본 `random_page_cost=4.0`(HDD 기준)을 사용해 `docker-compose.yml`의 SSD 기준(`random_page_cost=1.1`)과 불일치했기 때문.
  - *수정 및 결과:* `AbstractIntegrationTest`에 `-c random_page_cost=1.1`을 정합화한 결과, 플래너 힌트 0건으로 **`Index Scan using idx_papers_peer_reviewed_embedding_hnsw`**가 자연 선택되며 `shared hit 4,629 → 534` (**-88.5%**), 실행 시간 **`3.304 → 0.331 ms` (9.98×)** 달성.
  - *트랜잭션 분리:* `SearchPapersQueryHandler`에서 `@Transactional(readOnly = true)`를 제거해 `GeminiEmbeddingAdapter` 외부 HTTP 호출 중 DB 커넥션을 점유하지 않도록 차단.
- **Checkpoint 2 — `EXP-04` Docker Compose / `k6` / Cloud Run:**
  - `exp04-override.yml`로 부하 테스트 중 외부 API 키를 공백 처리해 사용자 Gemini 쿼터 소모 `0`을 보장하면서 순수 앱·DB·Redis 동시성 성능을 측정.
  - `benchmarks/sql/exp07_hybrid_explain.sql` 실행 중 PostgreSQL 문법(`EXPLAIN`이 `WITH` 앞에 위치) 오류를 즉시 발견·수정하고, `exp03_tree.js` / `exp04_concurrency_rampup.js` 쿼리 파라미터를 컨트롤러 실제 계약(`hops=3&maxNodes=30`)과 일치시킴.
  - `infra/cloudrun/service.yaml`에는 평문 시크릿 0건(Secret Manager `secretKeyRef` 전용)으로 패키징.

---

## 3. 구현 및 변경 내역
- **Checkpoint 1 (`827b651`, 푸시 완료):**
  - `V6__add_pgvector_embeddings.sql` (`CL-PPR-SQL-003`), `EmbeddingVector` (`CL-PPR-DOM-019`), `PaperSearchMode` (`CL-PPR-DOM-020`), `ReciprocalRankFusion` (`CL-PPR-DOM-018`), `TextEmbeddingPort` (`CL-PPR-POU-002`), `PaperVectorSearchPort` (`CL-PPR-POU-003`), `GeminiEmbeddingAdapter` (`CL-PPR-AOU-002`), `JdbcPaperVectorSearchAdapter` (`CL-PPR-AOU-003`), `PaperFilterSqlBuilder` (`CL-PPR-AOU-004`), `JdbcPaperSearchAdapter`/`SearchPapersQueryHandler`/`PaperSearchController`/`Dto` 수정, `openapi.yaml` (`0.7.0-v2.0`), Frontend 하이브리드 토글 + 테스트, `HybridSearchDomainUnitTest`, `PaperHybridSearchAndExp07IntegrationTest`.
- **Checkpoint 2:**
  - `docker-compose.yml` (`pgvector/pgvector:pg16`, `api` 서비스 활성화), `application.yml` (`SPRING_THREADS_VIRTUAL_ENABLED`, graceful shutdown, readiness/liveness 프로브), `.env.example` (1:1 동기화)
  - `infra/cloudrun/{service.yaml,README.md}`, `docs/adr/009-pgvector-rrf-hybrid-search-and-cloudrun-sizing.md`
  - `benchmarks/seed/load_benchmark_seed.sql`, `benchmarks/k6/{exp02_dryrun,exp03_tree,exp04_concurrency_rampup}.js`, `benchmarks/sql/exp07_hybrid_explain.sql`, `benchmarks/README.md`
  - `docs/benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md`, `EXPERIMENTS_MATRIX.md`, `README.md`, `WORK_DASHBOARD.md` (`14차`)

---

## 4. 검증 및 수치
- **상세 원문:** [`docs/benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md`](../benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md)
- **`EXP-07`:** `Recall@10` / `MRR@10` **`0.000 → 1.000`** (`0/8 → 8/8`), HNSW `shared hit 4,629 → 534` (**-88.5%**), `3.304 → 0.331 ms`, `429`→`LEXICAL_FALLBACK`
- **`EXP-04` (`Swap: 0B` 전후):** 콜드스타트 3회 중앙값 **`5.392 s`** (`5.363 / 5.392 / 5.587 s`), `60 VU` Spike **`p95 10.15 → 5.20 ms` (-48.8%)**, HikariCP 대기 **`41.20 → 17.37 ms` (-57.8%)**, **`507.48 req/s`**, 에러율 **`0.00%`**
- **최종 7대 Zero-Trust 감사 결과:**
  - Backend 클린 빌드 (`clean bootJar test --no-daemon`): **`BUILD SUCCESSFUL` (`37s`)**, **75/75 통과** (`ArchUnit` `10/10`, 경고 `0건`, 단일 `app.jar` `68,272,277 B`)
  - Frontend: `typecheck` · `lint` · `vitest` **`6 files / 12 tests` (`1.28s`)** · `vite build` (`403.25 kB / gzip 132.18 kB`)
  - 거버넌스·인덱스·환경변수·보안: `166/166` 컴포넌트(`--strict`, `--check`), `.env.example` 누락 `0건`, 평문 시크릿/H2/TS `any` `0건`, Docker 테스트 컨테이너 정리 완료(`down -v`)

---

## 5. 다음 작업 (Post-v2.0 선택 확장)
- [ ] 실제 `GEMINI_API_KEY` + `OPENALEX_API_KEY`를 활용한 골든 샘플 20편 `EvidenceVerifier` 모델 A/B 평가 및 대규모 시드 적재
- [ ] GCP Cloud Run + Cloud SQL (`pgvector`) + Memorystore Redis 실환경 배포 및 `minScale=0/1` 실 트래픽 측정
- [ ] *(선택)* `AUTHOR_TRAJECTORY` 6번째 관점 축 및 `observability` 프로필 Grafana 대시보드 JSON 추가
