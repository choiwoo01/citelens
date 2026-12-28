# CiteLens (`v2.3`) — 논문 의존성 트리 및 저자 관점 분석 플랫폼

> **동료심사 검증된 학술 논문**의 선행·후속 연구 계보(Dependency Tree), **다중 논문 5축 비교(`Diff Lens`)·저자 관점 진화 궤적(`AUTHOR_TRAJECTORY`)**, **실시간 DOI/arXiv 유입(OWASP API7 SSRF 방어)**을 원문 문장 근거 검증 · `pgvector` `halfvec` RRF 하이브리드 검색 · 비동기 Outbox 격리와 함께 제공하는 학술 분석 플랫폼입니다.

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

- **7개 Bounded Context:** `shared`, `paper`, `filterassist`, `dependencytree`, `lens`, `ingestion`, `analysisjob` (**`285개`** 등록 컴포넌트, **`Backend 173/173`** [`34 suites`, `ArchUnit` 포함] + **`Frontend 18 files / 42 passed`** + `validate_code_rules.py --strict` 이중 게이트 + 주기적 `Assume-Broken` 적대적 감사 원장 `AUDIT_LEDGER.json`)
- **외부 API 11종 ACL · 보안·예산 가드:** Gemini(`gemini-3.5-flash-lite` 필터 추천 / `gemini-helium` 5축·Diff·저자 궤적 / `gemini-embedding-2` 임베딩, 월간 Redis Lua 원자 예산 가드), OpenAlex(일 \$0.95 하드캡), Semantic Scholar(`x-api-key` 배치), arXiv, DBLP(`CS_AI`, 비-JSON 방어), Europe PMC(`BIOMED_HEALTH` + JATS XML), GROBID(TEI XML, XXE 방어), Retraction Watch/DOAJ/ICORE 로컬 권위 사전, **단건 유입 `SsrfUrlPolicy` + `SsrfSafeHttpClient`** (`Redirect.NEVER`, IPv4/IPv6 전환 대역 차단, `BoundedByteSubscriber`)
- **분산 Single-Flight · 관측성 · 운영 위생:** Redis UUID 토큰 + Lua 해제 락(`LockResult`: `Acquired`/`Busy`/`Unavailable`), Spring Boot 3.3.6 `OTEL_TRACING_ENDPOINT=false` 기본 비활성(인프로세스 `traceId` 유지, Collector 연결 시 `http://localhost:4318/v1/traces`), `MANUAL_INGESTION_ENABLED` 토글(Cloud Run `"false"` → `403`)

```mermaid
flowchart LR
    Client["React 18 + React Flow UI (v2.3)"] --> API["Spring Boot 3.3 Core API (Java 21, VT)"]
    subgraph Storage["영속 및 인메모리 제어 계층"]
        PG[("PostgreSQL 16 + pgvector\n(pg_trgm / tsvector / halfvec HNSW / CYCLE / Outbox)")]
        RD[("Redis 7\n(Cache / Lua Rate Limit / Budget / Single-Flight Lock)")]
    end
    subgraph Async["비동기 분석 · 파싱 계층"]
        Worker["Outbox Worker (SKIP LOCKED / Lease / DLQ)"]
        Parser["Europe PMC JATS + GROBID TEI (XXE 방어)"]
        Verifier["EvidenceVerifier (>= 0.90 원문 치환)"]
    end
    subgraph External["외부 의존성 (Resilience4j + SSRF 방어 격리)"]
        LLM["Gemini API (Filter / Lens / Diff / Trajectory / Embedding 2)"]
        Academic["OpenAlex / S2 / arXiv / DBLP / Europe PMC"]
    end
    API --> PG
    API --> RD
    API -->|"FR-201 / FR-403 / FR-404 / EXP-07 (Tx 외부, Fallback)"| LLM
    API -->|"FR-103 DOI/arXiv 유입 (SsrfSafeHttpClient)"| Academic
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

1. **실시간 DOI/arXiv/OpenAlex 논문 유입 (`FR-103` · `POST /api/v1/papers/import`):** 허용 HTTPS 호스트(`doi.org`/`arxiv.org`) 화이트리스트·IPv4/IPv6 전환 대역 SSRF 차단(`422 SSRF_BLOCKED`), `pg_advisory_xact_lock` 직렬화 멱등 적재(`201 Created` / `200 OK`), 선택적 즉시 768d 임베딩 생성
2. **자연어 필터 프리셋 추천 & Dry-Run (`FR-201`~`203`):** 연구 질문 1회 입력 → AI(장애 시 규칙 폴백)가 3종 전략(기초 계보·최신 급상승·실전 구현)과 예상 편수·제외 통계·연도 분포를 미리보기 → **`이 조건을 검색에 적용`** 클릭으로 `FR-101` 검색창에 즉시 반영
3. **논문 신뢰성 & 하이브리드 RRF 검색 (`FR-101`):** 분야 프로파일(`CS_AI`/`BIOMED_HEALTH`), 동료심사 기본 ON(프리프린트·철회 차단), `FWCI`/인용 가속도 정렬, 연도/최소 인용/코드 공개, **의미 하이브리드 (RRF)** 토글, Keyset 커서 페이징, **`+ 비교` 바구니(2~5편)** 선택
4. **5축 저자 관점 & Evidence Jump 원문 근거 검증 (`FR-401`·`402`·`502`·`NFR-07`):** 미분석 논문 `204 No Content`(`?allowEmpty=true`) 무소음 처리, 원문 매칭(`>= 0.90`) 치환, 근거 문장 클릭 시 **`EvidenceJumpDrawer`**(동일 섹션 전후 문맥 + `<mark>` 하이라이트 + 엄격 검증된 OA 외부 링크), 미검증 축 `OMITTED_UNVERIFIED` 격리
5. **다중 논문 5축 비교 매트릭스 · Diff Lens (`FR-403` · `POST /api/v1/lenses/compare`):** 2~5편 **0-LLM 비교 매트릭스**, 미분석 논문 Outbox 일괄 큐잉(`skippedEnqueuePaperIds` 분리), 버전 해시 SHA-256 캐시 기반 **합의점·상충점·연구 공백 종합**(single-flight 락 경합 `409 Conflict`, 철회 논문 `422`)
6. **저자 관점 진화 궤적 · `AUTHOR_TRAJECTORY` (`FR-404` · `GET /api/v1/papers/{paperId}/authors`, `GET /api/v1/authors/{authorId}/trajectory`, `POST /api/v1/authors/{authorId}/trajectory/jobs`):** 동료심사 분석 논문 2~6편 연대기 관점 변화 추출, 원문 문장 ID·인용구 검증(`VERIFIED`/`OMITTED_UNVERIFIED`), `stale` 지문 감지 및 수동 OpenAlex ID 조회(`allowEmpty=true` `204` 무소음)
7. **선행(`BACKWARD`) ↔ 후속(`FORWARD`) 의존성 트리 · 인용 문맥 · SPC 주경로 (`FR-301`·`302`·`303`):** 방향별 핵심 설명·접이식 가이드, **SPC 주경로(`1~5편`) 강조**, **절삭 사유 배지**(`HUB_PRUNED`/`DEPTH_LIMIT`/`MAX_NODES_CAP`/`CYCLE_REMOVED`/`COMPLETE`), 간선 클릭 시 **인용 입장(`SUPPORTING`/`CONTRASTING`/`MENTIONING`)·문맥 스니펫 카드**, 단일 클릭 노드 인스펙터, 브라우저형 이전/다음 히스토리
8. **연관 논문 & 철회 폭발 반경 분석 (`FR-304`):** Co-citation(`Prior Works`)·Bibliographic Coupling(`Derivative Works`, 400ms 벽시계 예산 + Redis 30분 캐시), 기준 논문 하위 1~3홉 철회 영향 반경(`LIMIT 101` `truncated` 가드, `METHODOLOGY`/`RESULT` 핵심 의존 수 집계, `CONTRASTING` 반박 인용 비위험 처리)
9. **내 연구 노트 & 딥링크 (`ResearchNotebook`):** `?paperId=` URL 딥링크 동기화, 열람·스크랩 논문, 필터 맥락, 관점·읽기 순서, 메모를 `localStorage`에 보관하고 **Markdown · BibTeX 복사** 및 **`.md` / `.csv` / `.json` 다운로드** 지원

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
- **적대적 감사 리포트 & 원장:** [docs/audits/](docs/audits/) · [AUDIT_LEDGER.json](docs/audits/AUDIT_LEDGER.json)

---

## 6. 데이터 출처 및 라이선스 고지 (Attribution)

- 인용 문맥·입장 분류 및 영향력 인용 지표는 [Semantic Scholar](https://www.semanticscholar.org/?utm_source=api) API 데이터를 활용해 보강됩니다.
- 그 외 서지·철회·오픈액세스 메타데이터는 OpenAlex(CC0), DBLP, Europe PMC, DOAJ, Retraction Watch, arXiv 공개 정책에 따라 연동합니다.
