# CiteLens — 논문 의존성 트리 및 저자 관점 분석 플랫폼

> **AI/CS Open Access 학술 논문**의 선행 연구 계보(Dependency Tree)와 저자의 핵심 관점(5축 Lens)을 **원문 문장 근거 검증**과 함께 빠르게 탐색하는 백엔드 중심 포트폴리오 프로젝트입니다.

---

## 1. 포트폴리오 포지셔닝 (`Capstone_AI_MoodSnapper` 대비 차별화)

기존 졸업작품(`Capstone_AI_MoodSnapper`)이 **실시간 통신(WebSocket) · 파일 전송 · Signed URL · 스트리밍 ZIP 서버리스 최적화**를 증명했다면, CiteLens는 아래와 같이 **완전히 다른 4대 백엔드 난제**를 동일 데이터셋·동일 컨테이너 리소스 상한에서의 **Before → After 정량 지표**로 증명합니다.

| 증명 영역 | 핵심 해결 전략 | 관련 ADR / 실험 |
| --- | --- | --- |
| **대규모 복합 검색 & Dry-Run** | `GIN(pg_trgm/tsvector)` + 복합/부분 인덱스 + Keyset 페이징, 화이트리스트 Filter AST, `statement_timeout`, 정규화 해시 Redis 캐시(스탬피드 방어), 상한/근사 집계 전환 | [ADR-001](docs/adr/001-single-postgresql-unified-store.md) · [ADR-006](docs/adr/006-filter-ast-and-dryrun-precision-tradeoff.md) · `EXP-01`, `EXP-02` |
| **인용 그래프(트리) 탐색 최적화** | 앱 재귀 N+1 금지, PostgreSQL `WITH RECURSIVE ... CYCLE` + `CROSS JOIN LATERAL` Top-M 절삭 + 양방향 커버링 인덱스 + 전순서 DAG + Redis 서브그래프 캐시 | [ADR-001](docs/adr/001-single-postgresql-unified-store.md) · `EXP-03` |
| **LLM 비용·장애 격리 & 환각 방어** | 읽기/쓰기 경로 분리(Transactional Outbox), `prompt_version` 추적, Short-Lock/Lease, 일 \$0.95 예산 하드캡, GROBID 문장 ID 앵커링($\ge 0.90$) 검증, 서킷 브레이커 + 규칙 폴백 | [ADR-003](docs/adr/003-outbox-async-author-lens-separation.md) · [ADR-004](docs/adr/004-short-lock-lease-and-budget-guard.md) · [ADR-005](docs/adr/005-sentence-anchor-evidence-verification.md) · `EXP-05` |
| **재현 가능한 데이터 적재·튜닝** | 학술 API ACL·Batch Coalescing, **JDBC Batch / PostgreSQL `COPY` + 멱등 `ON CONFLICT` Upsert**(재실행 중복 0건), HikariCP·Cloud Run 동시성·콜드스타트 튜닝 | [ADR-002](docs/adr/002-academic-api-acl-batch-and-idempotent-ingestion.md) · `EXP-04`, `EXP-06` |

---

## 2. 핵심 사용자 탐색 흐름 (3단계)

1. **필터 추천 & 고속 Dry-Run 미리보기 (`FR-100`, `FR-200`):** 자연어 고민 1회 입력 → 전략별 프리셋 3종(핵심 계보형 · 최신 동향형 · 실전 구현형) 변환 + 로컬 DB 병렬 Dry-Run + 과소 결과(`min_count < 2`) 자동 완화
2. **선행 의존성 트리 탐색 (`FR-300`):** 시드 논문 기준 선행 참고문헌 1~3홉 인용망 2단계 가지치기 + 사이클 제거 + 주/교차 간선(`PRIMARY`/`CROSS_LINK`) 및 추천 읽기 순서 DAG 투영
3. **저자 관점 5축 & 원문 근거 검증 (`FR-400`, `FR-500`):** `FRAMING`, `ASSUMPTIONS`, `POSITIONING`, `TRADEOFFS`, `LIMITATIONS` 추출 + `EvidenceVerifier` 원문 대조(`FULL_TEXT_VERIFIED` vs `ABSTRACT_ONLY` 배지 분리)

---

## 3. 목표 아키텍처

```mermaid
flowchart LR
    Client["React 18 + React Flow UI"] --> API["Spring Boot 3.3+ Core API (Java 21)"]

    subgraph Storage["영속 및 인메모리 제어 계층"]
        PG[("PostgreSQL 16\n(pg_trgm / tsvector / CYCLE / Outbox)")]
        RD[("Redis 7\n(Cache / Rate Limit / Budget)")]
    end

    subgraph Async["비동기 분석 · 파싱 계층"]
        Worker["Outbox Worker (SKIP LOCKED)"]
        GROBID["GROBID Container\n(OA PDF -> TEI XML)"]
        Verifier["EvidenceVerifier\n(Sentence-ID >= 0.90)"]
    end

    subgraph External["외부 의존성 (Resilience4j 보호)"]
        LLM["LLM API\n(Structured JSON)"]
        Academic["OpenAlex / S2 Batch / arXiv"]
    end

    API --> PG
    API --> RD
    API -->|"FR-201 (2s Timeout + Fallback)"| LLM
    PG --> Worker
    Worker --> RD
    Worker --> Academic
    Worker --> GROBID
    Worker --> LLM
    Worker --> Verifier
    Verifier --> PG
```

---

## 4. 기술 스택 및 실행 환경 기준

| 계층 | 채택 기술 | 비고 |
| --- | --- | --- |
| Core API | Java 21, Spring Boot 3.3+, HikariCP, Resilience4j | 컨테이너 `-Xmx640m` 상한 고정 |
| 주 저장소 | PostgreSQL 16 (`pg_trgm`, `tsvector`, `WITH RECURSIVE ... CYCLE`, JSONB) | 단일 RDBMS 통합 출발 ([ADR-001](docs/adr/001-single-postgresql-unified-store.md)) |
| 캐시 / 제어 | Redis 7 (Lua Token Bucket, 일일 예산 가드, 스탬피드 방어) | `maxmemory 192mb` |
| 프론트엔드 | React 18, TypeScript (`strict`), React Flow, Dagre | `v1.0` 착수 예정 |
| 관측성 / 검증 | OpenTelemetry, Micrometer, Prometheus, Grafana, `k6`, `WireMock`, `Testcontainers` | H2 인메모리 DB 금지 |
| 인프라 | Docker Compose (`profiles`: `app` / `grobid` / `loadtest` / `observability`) → Cloud Run + Cloud SQL | 부하·모니터링 메모리 경합 차단 |

---

## 5. 빠른 시작 (`Phase 0` 기준)

```bash
# 1) 환경변수 템플릿 복사 (발급 방법 및 Google AI Pro 활용법: docs/API_KEYS_GUIDE.md)
cp .env.example .env

# 2) 핵심 인프라 구동 (PostgreSQL 16 + Redis 7, 리소스 상한 적용)
docker compose --profile app up -d

# 3) 선택 프로필 (필요 시 개별 분리 실행 — 측정 시 loadtest와 app 경합 주의)
# docker compose --profile grobid up -d
# docker compose --profile observability up -d

# 4) Agent-First OOP · 코드 문서 · 양방향 인덱스 무결성 검증
python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict
python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --check
```

---

## 6. 핵심 문서 및 진행 현황 바로가기

- **프로젝트 작업 대시보드 (루트):** [WORK_DASHBOARD.md](WORK_DASHBOARD.md)
- **요구사항 명세서 (SRS `v0.3`):** [docs/프로젝트기획.md](docs/프로젝트기획.md)
- **API 계약 (OpenAPI `3.1.0`):** [docs/api/openapi.yaml](docs/api/openapi.yaml)
- **API 키 발급 & Google AI Pro 활용 가이드:** [docs/API_KEYS_GUIDE.md](docs/API_KEYS_GUIDE.md)
- **아키텍처 의사결정 기록:** [docs/adr/](docs/adr/) (`ADR-001` ~ `ADR-006`)
- **6대 정량 실험 매트릭스:** [docs/benchmarks/EXPERIMENTS_MATRIX.md](docs/benchmarks/EXPERIMENTS_MATRIX.md)
- **기계판독 코드 맵 인덱스:** [docs/code-map/INDEX.md](docs/code-map/INDEX.md) · [DEPENDENCY_GRAPH.md](docs/code-map/DEPENDENCY_GRAPH.md)
- **개발 일지 (가설·지표·실패/수정):** [docs/devlog/](docs/devlog/)
- **AI 에이전트 코딩 거버넌스 규칙:** [GEMINI.md](GEMINI.md) · [.agents/rules/](.agents/rules/)
