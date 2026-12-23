# CiteLens (`v2.0`) — 논문 의존성 트리 및 저자 관점 분석 플랫폼

> **동료심사 검증된 학술 논문**의 선행 연구 계보(Dependency Tree)와 저자의 핵심 관점(5축 Lens)을 **원문 문장 근거 검증 · `pgvector` RRF 하이브리드 검색 · 비동기 Outbox 격리**와 함께 탐색하는 백엔드 중심 포트폴리오 프로젝트입니다.

---

## 1. 포트폴리오 정량 증명 요약 (`EXP-01` ~ `EXP-07` **전체 실측 완료**)

기존 졸업작품(`Capstone_AI_MoodSnapper` — WebSocket · 파일 전송 · Signed URL · 스트리밍 ZIP)과 대비해, **대규모 복합/하이브리드 검색 · 그래프 탐색 · LLM 비용/장애 제어 · 동시성/적재 튜닝**을 동일 리소스 상한(`Swap: 0B`, `Testcontainers` PostgreSQL 16 + Redis 7, `k6`, `WireMock`)에서 증명했습니다.

| 실험 ID | 검증 영역 | Before → After 핵심 실측 결과 | 근거 리포트 / ADR |
| --- | --- | --- | --- |
| **`EXP-01`** | 복합 필터 검색 | `ILIKE`·`OFFSET` → `GIN(tsvector/pg_trgm)` + Keyset: **`2.202 ms → 0.322 ms` (-85.4%)** | [리포트 01](docs/benchmarks/2026-12-23-01-exp01-exp06-v1-baseline.md) · [ADR-001](docs/adr/001-single-postgresql-unified-store.md) |
| **`EXP-01B`** | 동료심사 Partial Index | 전체 인덱스 → `VERIFIED_HIGH`/`PEER_REVIEWED` 부분 인덱스: **FTS `-53.6%`, B-Tree `-50.0%`, `shared hit 556→253` (-54.5%)** | [리포트 02](docs/benchmarks/2026-12-23-02-exp01b-exp06-stage-a.md) · [ADR-008](docs/adr/008-soft-classification-peer-review-and-partial-index.md) |
| **`EXP-02`** | 필터 프리셋 Dry-Run | 정밀 `COUNT(*)` → `LIMIT 1001` + `statement_timeout` + Redis 해시 캐시: **`5.133 → 0.801 ms`**, Warm HTTP **`4.310 ms` (-86.0%)** | [리포트 03](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) · [ADR-006](docs/adr/006-filter-ast-and-dryrun-precision-tradeoff.md) |
| **`EXP-03`** | 인용 의존성 트리 | 앱 재귀 N+1 → `WITH RECURSIVE ... CYCLE` + `LATERAL` + Redis: **`124 → 1`쿼리, `17.56 → 1.03 ms`**, 오염(`retracted/concern/preprint`) 감지 | [리포트 03](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) · [ADR-001](docs/adr/001-single-postgresql-unified-store.md) |
| **`EXP-04`** | 동시성 · 콜드스타트 | `Hikari=2/VT=off` → `Hikari=10/VT=on` (`k6` `60 VU` Spike): **`p95 10.15 → 5.20 ms` (-48.8%)**, Hikari 대기 **`41.20 → 17.37 ms` (-57.8%)**, 콜드스타트 중앙값 **`5.392 s`** (`507.48 req/s`, 에러 `0.00%`) | [리포트 05](docs/benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md) · [ADR-009](docs/adr/009-pgvector-rrf-hybrid-search-and-cloudrun-sizing.md) |
| **`EXP-05`** | AI 비동기·근거 검증 | 동기 LLM → Outbox `SKIP LOCKED` + Lease + `EvidenceVerifier`: **`265.49 → 12.62 ms` (21.0×)**, 20스레드 중복 **`0건`**, 환각 노출 **`0건`**, `429`→DLQ | [리포트 04](docs/benchmarks/2026-12-23-04-exp05-v1-2-async-evidence-fault.md) · [ADR-003](docs/adr/003-outbox-async-author-lens-separation.md)~[005](docs/adr/005-sentence-anchor-evidence-verification.md) |
| **`EXP-06`** | 대량 멱등 적재 | 단건 `INSERT` → 다중 행 `INSERT ... RETURNING` + `ON CONFLICT`: **`721 → 186 ms` (3.88×)**, `5,376.3 rows/s`, 재실행 중복 **`0건`** | [리포트 02](docs/benchmarks/2026-12-23-02-exp01b-exp06-stage-a.md) · [ADR-002](docs/adr/002-academic-api-acl-batch-and-idempotent-ingestion.md) |
| **`EXP-07`** | 하이브리드 의미 검색 | `tsvector` 단독 → `pgvector` Partial HNSW(`768d`) + RRF: **`Recall@10` / `MRR@10` `0.000 → 1.000` (`0/8→8/8`)**, HNSW `shared hit 4,629 → 534` (**-88.5%**), **`3.304 → 0.331 ms`** | [리포트 05](docs/benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md) · [ADR-009](docs/adr/009-pgvector-rrf-hybrid-search-and-cloudrun-sizing.md) |

---

## 2. 아키텍처 (7개 Bounded Context · 헥사고날 · Hub-and-Spoke)

- **7개 Bounded Context:** `shared`, `paper`, `filterassist`, `dependencytree`, `lens`, `ingestion`, `analysisjob` (**166개** 등록 컴포넌트, `ArchUnit` `10/10` + `validate_code_rules.py --strict` 이중 게이트)
- **외부 API 11종 ACL 통합:** Gemini(`gemini-3.5-flash-lite` 필터 추천 / `gemini-helium` 5축 Lens / `gemini-embedding-2` 임베딩), OpenAlex(일 \$0.95 하드캡), Semantic Scholar(`x-api-key` 배치), arXiv, DBLP(`CS_AI`), Europe PMC(`BIOMED_HEALTH` + JATS XML), GROBID(TEI XML, XXE 방어), Retraction Watch/DOAJ/ICORE 로컬 권위 사전

```mermaid
flowchart LR
    Client["React 18 + React Flow UI (v2.0)"] --> API["Spring Boot 3.3 Core API (Java 21, VT)"]
    subgraph Storage["영속 및 인메모리 제어 계층"]
        PG[("PostgreSQL 16 + pgvector\n(pg_trgm / tsvector / Partial HNSW / CYCLE / Outbox)")]
        RD[("Redis 7\n(Cache / Lua Rate Limit / Short-Lock)")]
    end
    subgraph Async["비동기 분석 · 파싱 계층"]
        Worker["Outbox Worker (SKIP LOCKED / Lease / DLQ)"]
        Parser["Europe PMC JATS + GROBID TEI (XXE 방어)"]
        Verifier["EvidenceVerifier (>= 0.90 원문 치환)"]
    end
    subgraph External["외부 의존성 (Resilience4j 격리)"]
        LLM["Gemini API (Filter / Lens / Embedding 2)"]
        Academic["OpenAlex / S2 / arXiv / DBLP / Europe PMC"]
    end
    API --> PG
    API --> RD
    API -->|"FR-201 / EXP-07 (Tx 외부, Fallback)"| LLM
    PG --> Worker
    Worker --> RD
    Worker --> Academic
    Worker --> Parser
    Worker --> LLM
    Worker --> Verifier
    Verifier --> PG
```

---

## 3. 빠른 시작 (`Docker Compose` / `k6` 재현 / `Cloud Run`)

```bash
# 1) 환경변수 템플릿 복사 (발급 가이드: docs/API_KEYS_GUIDE.md)
cp .env.example .env

# 2) 핵심 스택 기동 (pgvector/pgvector:pg16 + redis:7 + citelens-api -Xmx640m)
docker compose --profile app up -d --build

# 3-A) 실제 유명 AI 논문 60편 적재 (OpenAlex + DBLP/S2/Europe PMC)
./scripts/ingest-seed.sh --domains llm_rag_agent --limit 10 --hops 0   # 빠른 테스트 (10편)
./scripts/ingest-seed.sh --limit 60 --hops 1 --max-refs 10            # 전체 60편 + 1홉 확장
# 또는 단발 CLI 실행 (포트 충돌 없이 적재 후 자동 종료):
# java -jar backend/build/libs/app.jar --spring.main.web-application-type=none \
#   --citelens.cli.ingest-seed=true --citelens.cli.seed-domains=llm_rag_agent \
#   --citelens.cli.seed-limit=10 --citelens.cli.seed-hops=0

# 3-B) 또는 벤치마크용 합성 시드 적재 (10,000편 + 허브 그래프 + 768d 벡터)
docker exec -i citelens-postgres psql -U citelens -d citelens < benchmarks/seed/load_benchmark_seed.sql
docker compose --profile loadtest run --rm -e BASE_URL=http://api:8080 k6 run /scripts/exp04_concurrency_rampup.js

# 4) 정리
docker compose --profile app down -v
```

- **Cloud Run 배포 패키징:** [`infra/cloudrun/service.yaml`](infra/cloudrun/service.yaml) · [`infra/cloudrun/README.md`](infra/cloudrun/README.md) (Secret Manager `secretKeyRef` 전용, 평문 시크릿 `0건`)

---

## 4. 핵심 문서 바로가기
- **루트 작업 대시보드:** [WORK_DASHBOARD.md](WORK_DASHBOARD.md)
- **요구사항 명세서 (SRS):** [docs/프로젝트기획.md](docs/프로젝트기획.md) · **OpenAPI (`0.7.0-v2.0`):** [docs/api/openapi.yaml](docs/api/openapi.yaml)
- **외부 API 전수 조사 & 발급 가이드:** [docs/API_KEYS_GUIDE.md](docs/API_KEYS_GUIDE.md)
- **ADR (`001`~`009`):** [docs/adr/](docs/adr/)
- **벤치마크 매트릭스 & 리포트:** [docs/benchmarks/EXPERIMENTS_MATRIX.md](docs/benchmarks/EXPERIMENTS_MATRIX.md)
- **기계판독 코드 맵 인덱스:** [docs/code-map/INDEX.md](docs/code-map/INDEX.md) · [DEPENDENCY_GRAPH.md](docs/code-map/DEPENDENCY_GRAPH.md)
- **개발 일지:** [docs/devlog/](docs/devlog/)
