# CiteLens (`v2.1`) — 논문 의존성 트리 및 저자 관점 분석 플랫폼

> **동료심사 검증된 학술 논문**의 선행·후속 연구 계보(Dependency Tree)와 저자의 핵심 관점(5축 Lens)을 **원문 문장 근거 검증 · `pgvector` `halfvec` RRF 하이브리드 검색 · 비동기 Outbox 격리**와 함께 탐색하는 학술 분석 백엔드 플랫폼입니다.

---

## 1. 핵심 아키텍처 · 성능 정량 검증 요약 (`EXP-01` ~ `EXP-08` + 실데이터 검증 완료)

**대규모 복합/하이브리드 검색 · 인용 그래프 탐색 · LLM 비용/장애 제어 · 동시성/적재 튜닝**을 리소스 상한이 고정된 환경(`Testcontainers` PostgreSQL 16 + Redis 7, `k6`, `WireMock`, OpenAlex S3 `500,000편`)에서 동일 조건 Before → After로 검증했습니다.

| 실험 ID | 검증 영역 | Before → After 핵심 실측 결과 | 근거 리포트 / ADR |
| --- | --- | --- | --- |
| **`EXP-01`** | 복합 필터 검색 | `ILIKE`·`OFFSET` → `GIN(tsvector/pg_trgm)` + Keyset: **`2.202 ms → 0.322 ms` (-85.4%)** | [리포트 01](docs/benchmarks/2026-12-23-01-exp01-exp06-v1-baseline.md) · [ADR-001](docs/adr/001-single-postgresql-unified-store.md) |
| **`EXP-01B`** | 동료심사 Partial Index | 전체 인덱스 → `VERIFIED_HIGH`/`PEER_REVIEWED` 부분 인덱스: **FTS `-53.6%`, B-Tree `-50.0%`, `shared hit 556→253` (-54.5%)** | [리포트 02](docs/benchmarks/2026-12-23-02-exp01b-exp06-stage-a.md) · [ADR-008](docs/adr/008-soft-classification-peer-review-and-partial-index.md) |
| **`EXP-02`** | 필터 프리셋 Dry-Run | 정밀 `COUNT(*)` → `LIMIT 1001` + `statement_timeout` + Redis 해시 캐시: **`5.133 → 0.801 ms`**, Warm HTTP **`4.310 ms` (-86.0%)** | [리포트 03](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) · [ADR-006](docs/adr/006-filter-ast-and-dryrun-precision-tradeoff.md) |
| **`EXP-03`** | 인용 의존성 트리 | 앱 재귀 N+1 → `WITH RECURSIVE ... CYCLE` + `LATERAL` + 양방향 인덱스 + Redis: **`124 → 1`쿼리, `BACKWARD 0.071 ms` / `FORWARD 0.118 ms`**, 오염(`retracted/concern/preprint`) 감지 | [리포트 03](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) · [라이브 리포트](docs/benchmarks/2026-12-24-02-live-ui-browser-and-perf-report.md) |
| **`EXP-04`** | 동시성 · 콜드스타트 | `Hikari=2/VT=off` → `Hikari=10/VT=on` (`k6` `60 VU` Spike): **`p95 10.15 → 5.20 ms` (-48.8%)**, Hikari 대기 **`41.20 → 17.37 ms` (-57.8%)**, 콜드스타트 중앙값 **`5.392 s`** (`507.48 req/s`, 에러 `0.00%`) | [리포트 05](docs/benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md) · [ADR-009](docs/adr/009-pgvector-rrf-hybrid-search-and-cloudrun-sizing.md) |
| **`EXP-05`** | AI 비동기·근거 검증 | 동기 LLM → Outbox `SKIP LOCKED` + Lease + `EvidenceVerifier`: **`265.49 → 12.62 ms` (21.0×)**, 20스레드 중복 **`0건`**, 환각 노출 **`0건`**, `429`→DLQ | [리포트 04](docs/benchmarks/2026-12-23-04-exp05-v1-2-async-evidence-fault.md) · [ADR-003](docs/adr/003-outbox-async-author-lens-separation.md)~[005](docs/adr/005-sentence-anchor-evidence-verification.md) |
| **`EXP-06`** | 대량 멱등 적재 | 단건 `INSERT` → 다중 행 `INSERT ... RETURNING` + `ON CONFLICT`: **`721 → 186 ms` (3.88×)**, `5,376.3 rows/s`, 재실행 중복 **`0건`** | [리포트 02](docs/benchmarks/2026-12-23-02-exp01b-exp06-stage-a.md) · [ADR-002](docs/adr/002-academic-api-acl-batch-and-idempotent-ingestion.md) |
| **`EXP-07`** | 하이브리드 의미 검색 | `tsvector` 단독 → `pgvector` Partial HNSW(`768d`) + RRF: **`Recall@10` / `MRR@10` `0.000 → 1.000` (`0/8→8/8`)**, HNSW `shared hit 4,629 → 534` (**-88.5%**), **`3.304 → 0.331 ms`** | [리포트 05](docs/benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md) · [실데이터 백필 리포트](docs/benchmarks/2026-12-24-03-real-corpus-s2-and-hybrid-backfill.md) |
| **`EXP-08`** | 50만 편 스케일업 & `pgvector 1.0` | `vector(768)` → `halfvec(768)`(`1,829.86→915.02 MB`, **`2.76×` 빌드**), `fwci>=50` 오버필터링 **`1/10 → 10/10` (`Recall 0.10→0.90`)**, `FORWARD` 3홉 **`hit -96.5%`**, 패싯 MV **`199.179 → 0.131 ms` (`1,520×`)** | [리포트 06](docs/benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md) · [ADR-010](docs/adr/010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md) |

### 라이브 실데이터 (`OpenAlex` + `Semantic Scholar` + `DBLP` + `Gemini`) 검증 하이라이트
- **실데이터 코퍼스:** 4개 분야 60편 시드 + 1홉 → 고유 논문 **`333편`**, 실제 인용 간선 **`1,256건`** (`VERIFIED_HIGH 210` · `PEER_REVIEWED 57` · `PREPRINT 66`), **`S2_API_KEY` 보강 `218편` (65.5%)**
- **실논문 `pgvector` 백필:** `gemini-embedding-2` (768d) **`333 / 333` (100%, 실패 `0건`)** → 실데이터 질의 `LEXICAL → HYBRID_RRF`: **`0→5건`** (`FlashAttention`, `Speculative Decoding`), **`1→5건`** (`Corrective RAG`, `Self-RAG`, `HyDE`), **`2→5건`** (`PagedAttention`, `GQA`, `Ring Attention`)
- **라이브 Gemini (`degradedMode=false`):** `FilterAssist` Cold `2,405.59 ms` → Warm Redis HIT **`21.57 ms`** (**111.5×, -99.1%**), `Lens` 5축 추출 **`4,142.12 ms`** (`DONE`, **5축 전원 검증 `omitted=[]`**, `1,873`/`943` 토큰) — [라이브 실측 리포트](docs/benchmarks/2026-12-24-02-live-ui-browser-and-perf-report.md)

---

## 2. 아키텍처 & 품질 게이트

- **7개 Bounded Context:** `shared`, `paper`, `filterassist`, `dependencytree`, `lens`, `ingestion`, `analysisjob` (**`189개`** 등록 컴포넌트, **`Backend 87/87`** [`ArchUnit 10/10`] + **`Frontend 8 files / 18 passed`** + `validate_code_rules.py --strict` 이중 게이트)
- **외부 API 11종 ACL 통합:** Gemini(`gemini-3.5-flash-lite` 필터 추천 / `gemini-helium` 5축 Lens / `gemini-embedding-2` 임베딩), OpenAlex(일 \$0.95 하드캡), Semantic Scholar(`x-api-key` 배치), arXiv, DBLP(`CS_AI`, 비-JSON 방어), Europe PMC(`BIOMED_HEALTH` + JATS XML), GROBID(TEI XML, XXE 방어), Retraction Watch/DOAJ/ICORE 로컬 권위 사전
- **관측성 · 운영 위생:** Spring Boot 3.3.6 `OTEL_TRACING_ENDPOINT=false` 기본 비활성(인프로세스 `traceId` 유지, Collector 연결 시 `http://localhost:4318/v1/traces`), `MANUAL_INGESTION_ENABLED` 토글(Cloud Run `"false"` → `403`)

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

## 3. 핵심 사용자 워크플로우 (UI — `citelens.css` 디자인 시스템)

1. **자연어 필터 프리셋 추천 & Dry-Run (`FR-201`~`203`):** 연구 질문 1회 입력 → AI(장애 시 규칙 폴백)가 3종 전략(기초 계보·최신 급상승·실전 구현)과 예상 편수·제외 통계·연도 분포를 미리보기 → **`이 조건을 검색에 적용`** 클릭으로 `FR-101` 검색창에 즉시 반영
2. **논문 신뢰성 & 하이브리드 RRF 검색 (`FR-101`):** 분야 프로파일(`CS_AI`/`BIOMED_HEALTH`), 동료심사 기본 ON(프리프린트·철회 차단), `FWCI`/인용 가속도 정렬, 연도/최소 인용/코드 공개, **의미 하이브리드 (RRF)** 토글, Keyset 커서 페이징
3. **선행(`BACKWARD`) ↔ 후속(`FORWARD`) 의존성 트리 (`FR-301`·`302`):** 방향별 핵심 설명·신뢰 등급 범례·접이식 사용 가이드, 단일 클릭 **선택 노드 상세 인스펙터**(선행/후속 직접 연결·중심 전환·5축 관점·스크랩), **`◀ 이전 / ▶ 다음 / 처음으로`** 방문 히스토리 및 경로 브레드크럼, 추천 읽기 순서 단계 이동
4. **5축 저자 관점 & 원문 근거 검증 (`FR-401`·`402`·`502`):** 미분석 논문은 `204 No Content`(`?allowEmpty=true`)로 콘솔 `404` 소음 없이 **즉시 분석 액션 카드** 표시 + 선택형 **`미분석 논문 자동 초록 분석`** 토글, 원문 매칭(`>= 0.90`) 치환 및 미검증 축 `OMITTED_UNVERIFIED` 격리
5. **내 연구 노트 (`ResearchNotebook`):** 열람·스크랩 논문, 당시 필터/프리셋 맥락, 저장된 5축 관점·인용구, 읽기 순서, 한 줄 메모를 `localStorage`에 자동 보관하고 단건/일괄 **Markdown · BibTeX 복사** 및 **`.md` / `.csv`(UTF-8 BOM) / `.json` 다운로드** 지원

---

## 4. 빠른 시작 (`Docker Compose` / 실데이터 적재 / `k6` 재현 / `Cloud Run`)

```bash
# 1) 환경변수 템플릿 복사 (발급 가이드: docs/API_KEYS_GUIDE.md)
cp .env.example .env

# 2) 핵심 스택 기동 (pgvector/pgvector:pg16 + redis:7 + citelens-api -Xmx640m)
docker compose --profile app up -d --build

# 3-A) 실제 유명 AI 논문 60편 적재 + 768d 임베딩 백필
./scripts/ingest-seed.sh --domains llm_rag_agent --limit 15 --hops 1 --max-refs 5
./scripts/ingest-seed.sh --domains vision_diffusion --limit 15 --hops 1 --max-refs 5
./scripts/ingest-seed.sh --domains graph_ir --limit 15 --hops 1 --max-refs 5
./scripts/ingest-seed.sh --domains ml_systems --limit 15 --hops 1 --max-refs 5
./scripts/backfill-embeddings.sh --batch-size 50 --max-batches 20

# 3-B) 또는 벤치마크용 합성 시드 적재 (10,000편 + 허브 그래프 + 768d 벡터)
docker exec -i citelens-postgres psql -U citelens -d citelens < benchmarks/seed/load_benchmark_seed.sql
docker compose --profile loadtest run --rm -e BASE_URL=http://api:8080 k6 run /scripts/exp04_concurrency_rampup.js

# 4) 프론트엔드 로컬 개발 서버 (http://localhost:5173)
npm --prefix frontend run dev -- --port 5173

# 5) 정리
docker compose --profile app down -v
```

- **Cloud Run 배포 패키징:** [`infra/cloudrun/service.yaml`](infra/cloudrun/service.yaml) · [`infra/cloudrun/README.md`](infra/cloudrun/README.md) (Secret Manager `secretKeyRef` 전용, 평문 시크릿 `0건`)

---

## 5. 핵심 문서 바로가기
- **루트 작업 대시보드:** [WORK_DASHBOARD.md](WORK_DASHBOARD.md)
- **요구사항 명세서 (SRS):** [docs/프로젝트기획.md](docs/프로젝트기획.md) · **OpenAPI:** [docs/api/openapi.yaml](docs/api/openapi.yaml)
- **외부 API 전수 조사 & 발급 가이드:** [docs/API_KEYS_GUIDE.md](docs/API_KEYS_GUIDE.md)
- **ADR (`001`~`011`, `017`):** [docs/adr/](docs/adr/) · **의사결정 회고:** [DECISION_RETROSPECTIVE.md](docs/architecture/DECISION_RETROSPECTIVE.md)
- **벤치마크 매트릭스 & 리포트:** [docs/benchmarks/EXPERIMENTS_MATRIX.md](docs/benchmarks/EXPERIMENTS_MATRIX.md) · [라이브 E2E 리포트](docs/benchmarks/2026-12-24-02-live-ui-browser-and-perf-report.md) · [실데이터/백필 리포트](docs/benchmarks/2026-12-24-03-real-corpus-s2-and-hybrid-backfill.md) · [500K 스케일업 리포트](docs/benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md)
- **기계판독 코드 맵 인덱스:** [docs/code-map/INDEX.md](docs/code-map/INDEX.md) · [DEPENDENCY_GRAPH.md](docs/code-map/DEPENDENCY_GRAPH.md)
- **개발 일지:** [docs/devlog/](docs/devlog/)
