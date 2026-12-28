# CiteLens 작업 확인 대시보드 (`WORK_DASHBOARD.md`)

> 이 문서는 **사용자가 프로젝트 루트에서 AI 에이전트의 모든 작업 과정·설계 의도·진행 현황·검증 결과를 한눈에 이해하고 검수**할 수 있도록 매 작업 턴마다 자동 갱신되는 중앙 대시보드입니다.

---

## 1. 프로젝트 스냅샷

- **프로젝트:** CiteLens — 논문 의존성 트리 및 저자 관점 분석 플랫폼
- **현재 마일스톤:** **`CiteLens v2.3 (Stage 4)` 완료 · 적대적 차분 감사 CP1(`23/23`) & Gate #3(`8/8`) 통과** (`285개` 컴포넌트, Backend **173/173** [`34 suites`] + `Vitest` **18 files / 42 tests**, **`EXP-08` 500K 실데이터 완료**, Track C 클라우드 배포 보류)
- **핵심 엔지니어링 초점:** **대규모 복합·하이브리드 검색 · 인용 그래프 탐색 최적화 · LLM 비용/장애 제어 · 재현 가능한 쿼리/적재 튜닝**의 정량 검증
- **목표 기술 스택:** `Java 21 + Spring Boot 3.3+`, `PostgreSQL 16` (`pg_trgm`/`tsvector`/`CYCLE`), `Redis 7`, `React 18 + TypeScript + React Flow`, `GROBID`, `Resilience4j`, `OpenTelemetry`, `Testcontainers`, `k6 + WireMock`
- **아키텍처 원칙:** AI-Agent-First OOP — 7개 Bounded Context 수직 슬라이스 + 헥사고날 아키텍처 + 4중 강제 체계(규칙 · 스킬 · `SessionStart`/`PreToolUse`/`Stop` 훅 · Git `pre-commit`) + **주기적 전면 불신(`Assume-Broken`) 적대적 차분 감사**([`AUDIT_LEDGER.json`](docs/audits/AUDIT_LEDGER.json))

---

## 2. 아키텍처 · 모듈 건강도 (자동 동기화)

<!-- AUTO-DASHBOARD-METRICS:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 갱신합니다.

| 지표 | 현재 값 | 비고 |
| --- | --- | --- |
| 아키텍처 상태 | `활성 컴포넌트 285개 인덱싱 완료` | [코드 맵 인덱스](docs/code-map/INDEX.md) |
| 등록 컴포넌트 / Feature | `285` / `7` | 목표 Bounded Context 7개 |
| 정방향·크로스스택 엣지 | `1059` | DB 테이블 `14` · 엔드포인트 `17` |
| 자동 매칭 테스트 파일 | `53` | `backend/src/test`, `frontend/src/**/*.test.*` |
<!-- AUTO-DASHBOARD-METRICS:END -->

---

## 3. 요구사항(`FR` / `NFR`) 진행 현황판

| ID | 요구사항명 | 도입 버전 | 상태 | 구현 컴포넌트 ID | 근거 / 검증 링크 |
| --- | --- | --- | --- | --- | --- |
| `FR-101` | 연구자 고급 필터 검색 | `v1.0`→`Stage A` | **신뢰성 필터·FWCI·Partial Index 완료** | `CL-PPR-SQL-002`, `CL-PPR-DOM-009~016`, `CL-PPR-AOU-001`, `CL-PPR-CMP-001` | [EXP-01B 리포트](docs/benchmarks/2026-12-23-02-exp01b-exp06-stage-a.md) · [개발 일지 05](docs/devlog/2026-12-23-05-stage-a-domain-profiles-peer-review.md) |
| `FR-102` | Hub-and-Spoke 정규화·동료심사 판정·적재 | `v1.0`→`Stage A` | **다중 신호 판정·다중 행 Upsert 완료** | `CL-PPR-DOM-017`, `CL-ING-POU-003`, `CL-ING-AOU-001~007` | [ADR-007](docs/adr/007-hub-and-spoke-domain-enrichment-and-local-catalogs.md) · [EXP-06 리포트](docs/benchmarks/2026-12-23-02-exp01b-exp06-stage-a.md) |
| `FR-103` | 실시간 DOI/arXiv/OpenAlex 유입 & SSRF 방어 | `v2.3` | **구현·감사 완료** (`SsrfUrlPolicy`+`SsrfSafeHttpClient`, `pg_advisory_xact_lock`, `201`/`200`, UI 바) | `CL-SHR-DOM-004`, `CL-ING-AOU-017`, `CL-ING-AIN-005`, `CL-ING-MDL/API/HOK/CMP-001` | [CP1 감사](docs/audits/2026-12-28-03-stage4-checkpoint1-backend.md) · [Gate #3 감사](docs/audits/2026-12-28-04-stage4-v2-3-zero-trust-gate3.md) |
| `FR-104` | OpenAlex S3 Parquet DuckDB ETL & 증분·병합 동기화 | `v2.1` | **`v2.1` 완료** (`500K` 실데이터 `130s` 추출 · `COPY 205s` · `1.66M` 간선 · `0` 고아) | `CL-PPR-SQL-004`, `scripts/etl/*` | [EXP-08 리포트](docs/benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md) · [개발 일지 10](docs/devlog/2026-12-24-10-v2-1-stage2-exp08-500k-halfvec-mv.md) |
| `FR-201` | 자연어 → 구조화 필터 프리셋 변환 | `v1.1` | **구현 완료** (`gemini-3.5-flash-lite` + 서킷 브레이커 + 규칙 폴백) | `CL-FLT-DOM-001`, `CL-FLT-DOM-003`, `CL-FLT-DOM-007`, `CL-FLT-AOU-001`, `CL-FLT-APP-001`, `CL-FLT-AIN-002`, `CL-FLT-CMP-001` | [개발 일지 06](docs/devlog/2026-12-23-06-stage-b-v1-1-filterassist-tree-ratelimit.md) |
| `FR-202` | 고속 Dry-Run 미리보기 | `v1.1` | **구현·`EXP-02` 실측 완료** (`LIMIT 1001` + `statement_timeout` + Redis 해시 캐시) | `CL-FLT-DOM-002`, `CL-FLT-DOM-005`, `CL-FLT-DOM-006`, `CL-FLT-AOU-002`, `CL-FLT-AOU-003`, `CL-FLT-CMP-001` | [EXP-02/03 리포트](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) |
| `FR-203` | 과소 결과(0건) 방지 조건 자동 완화 | `v1.1` | **구현 완료** (3단계 상태 머신, `RETRACTED` 제외 불변) | `CL-FLT-DOM-004`, `CL-FLT-DOM-008`, `CL-FLT-APP-001`, `CL-FLT-CMP-001` | [개발 일지 06](docs/devlog/2026-12-23-06-stage-b-v1-1-filterassist-tree-ratelimit.md) |
| `FR-301` | 2단계 엣지 가중치 산정 및 가지치기 | `v1.1` | **구현·`EXP-03` 실측 완료** (`WITH RECURSIVE` + `LATERAL` + Redis + React Flow) | `CL-TRE-DOM-001~005`, `CL-TRE-AOU-001~002`, `CL-TRE-APP-001`, `CL-TRE-AIN-001~002`, `CL-TRE-HOK-001`, `CL-TRE-CMP-001` | [EXP-02/03 리포트](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) |
| `FR-302` | 사이클 제거 및 읽기 순서 트리 투영 | `v1.1` | **구현 완료** (`CYCLE` 절 + 전순서 DAG + 철회/우려/프리프린트 경고 배너) | `CL-TRE-DOM-004~005`, `CL-TRE-AOU-001`, `CL-TRE-MDL-001`, `CL-TRE-HOK-001`, `CL-TRE-CMP-001` | [EXP-02/03 리포트](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) |
| `FR-303` | S2 인용 문맥·입장 분류·SPC 주경로·절삭 사유 | `v2.2` | **구현·감사 완료** (`V9` 직렬화 `1,180자` 가드, 공유 S2 CB/Bulkhead, 연속 SPC `1~5편`, 간선 문맥 카드) | `CL-TRE-SQL-002`, `CL-TRE-DOM-007~010`, `CL-ING-DOM-004`, `CL-ING-AOU-013~014`, `CL-TRE-CMP-004` | [CP1 감사](docs/audits/2026-12-28-01-stage3-checkpoint1-backend.md) · [개발 일지](docs/devlog/2026-12-28-01-stage3-v2-2-graph-deepening-evidence-jump.md) |
| `FR-304` | 연관 논문 추천 & 철회 폭발 반경 1~3홉 | `v2.2` | **구현·감사 완료** (`400ms` 벽시계 예산+Redis 30분 캐시, `1s`+`LIMIT 101` `truncated`, `SeedInfo` 보존) | `CL-TRE-DOM-011~012`, `CL-TRE-AOU-003~005`, `CL-TRE-HOK-003~004`, `CL-TRE-CMP-005~006` | [CP1 감사](docs/audits/2026-12-28-01-stage3-checkpoint1-backend.md) · [Gate #2 감사](docs/audits/2026-12-28-02-stage3-v2-2-zero-trust-gate2.md) |
| `FR-401` | 단일 논문 완결형 5축 저자 관점 추출 | `v1.0/v1.2` | **완료** (초록 `EvidenceVerifier` + 본문 전략 파싱 + 무결성 가드) | `CL-LNS-DOM-001~009`, `CL-LNS-APP-001~003`, `CL-LNS-AOU-001~004`, `CL-LNS-CMP-001` | [개발 일지 07](docs/devlog/2026-12-23-07-stage-c-v1-2-outbox-evidence-biomed.md) |
| `FR-402` | 문장 ID 기반 원문 근거 검증 및 신뢰도 배지 | `v1.2` | **구현·`EXP-05` 검증 완료** (GROBID/JATS + `>=0.90` 원본 치환 + 1회 재시도 + `OMITTED_UNVERIFIED`) | `CL-LNS-DOM-006~009`, `CL-LNS-AOU-003~004`, `CL-LNS-APP-003`, `CL-LNS-CMP-001` | [EXP-05 리포트](docs/benchmarks/2026-12-23-04-exp05-v1-2-async-evidence-fault.md) |
| `FR-403` | 다중 논문(2~5편) 5축 비교 매트릭스·종합 (`Diff Lens`) | `v2.3` | **구현·감사 완료** (`V10`, 0-LLM 매트릭스, SHA-256 캐시 종합, single-flight `409`, Outbox 일괄 큐잉) | `CL-LNS-SQL-002`, `CL-LNS-DOM-010`, `CL-LNS-AIN-004~005`, `CL-LNS-AOU-009~010`, `CL-LNS-HOK-002`, `CL-LNS-CMP-003` | [CP1 감사](docs/audits/2026-12-28-03-stage4-checkpoint1-backend.md) · [Gate #3 감사](docs/audits/2026-12-28-04-stage4-v2-3-zero-trust-gate3.md) |
| `FR-404` | 저자 관점 진화 궤적 (`AUTHOR_TRAJECTORY`) | `v2.3` | **구현·감사 완료** (2~6편 연대기 변화, 문장 ID 검증, `stale` 지문, `204` 무소음, 동기 `200`/`409`) | `CL-LNS-SQL-002`, `CL-LNS-DOM-011~012`, `CL-LNS-AIN-006~007`, `CL-LNS-HOK-003`, `CL-LNS-CMP-004` | [CP1 감사](docs/audits/2026-12-28-03-stage4-checkpoint1-backend.md) · [Gate #3 감사](docs/audits/2026-12-28-04-stage4-v2-3-zero-trust-gate3.md) |
| `FR-501` | 외부 소스 중앙 Rate Limit·배치 병합·예산 통제 | `v1.1`→`v1.2` | **구현 완료** (Redis Lua + DBLP CS/AI + Europe PMC BIOMED Spoke) | `CL-ING-POU-004`, `CL-ING-AOU-008~010`, `CL-ING-DOM-002` | [개발 일지 07](docs/devlog/2026-12-23-07-stage-c-v1-2-outbox-evidence-biomed.md) |
| `FR-502` | 중복 분석 방지(Short-Lock+Lease)·비동기 상태 관리 | `v1.2` | **구현·`EXP-05` 실측 완료** (`202 Accepted`, Outbox `SKIP LOCKED`, Fencing, 백오프, DLQ) | `CL-JOB-DOM-001~004`, `CL-JOB-PIN-001~003`, `CL-JOB-APP-001~003`, `CL-JOB-AOU-001~002`, `CL-JOB-AIN-001~003` | [EXP-05 리포트](docs/benchmarks/2026-12-23-04-exp05-v1-2-async-evidence-fault.md) |
| `NFR-01` | 응답 지연 (Dry-Run p95 200ms / E2E 2.5s) | `v1.1` | **실측 달성** (Dry-Run `0.801ms`, Redis `4.310ms`, Hybrid HNSW `0.331ms`) | `CL-PPR-AOU-001/003`, `CL-FLT-AOU-002/003` | [EXP-02 리포트](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) · [EXP-07 리포트](docs/benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md) |
| `NFR-02` | 응답 지연 (3홉 트리 p95 500ms / 캐시 50ms) | `v1.1` | **실측 달성** (`17.56→1.03ms`, `0.130ms`/`hit=40`) | `CL-TRE-AOU-001/002` | [EXP-03 리포트](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) |
| `NFR-03` | 비용·호출 안전성 (429 0건, 일 \$0.95 하드캡) | `v1.1`→`v2.1` | **분산 검증 완료** (Redis Lua Rate Limit + **Redis Lua 일일 예산 가드** + 20스레드 중복 `0건`) | `CL-ING-AOU-008`, `CL-ING-AOU-012`, `CL-ING-POU-005`, `CL-ING-DOM-002`, `CL-JOB-AOU-001` | [개발 일지 26-01](docs/devlog/2026-12-26-01-v2-1-runtime-safety-audit-fixes.md) · [EXP-05 리포트](docs/benchmarks/2026-12-23-04-exp05-v1-2-async-evidence-fault.md) |
| `NFR-04` | 정합성·환각 방어 (0건율 0%, 검증률 100%) | `v1.1~v1.2` | **검증 완료** (자동 완화 + `EvidenceVerifier >=0.90`, 환각 `0건`) | `CL-FLT-DOM-008`, `CL-LNS-DOM-008` | [EXP-05 리포트](docs/benchmarks/2026-12-23-04-exp05-v1-2-async-evidence-fault.md) |
| `NFR-05` | 장애 격리·가용성 (20% 장애 시 99%+ 유지) | `v1.2` | **WireMock 검증 완료** (Toxiproxy 카오스는 `EXP-10` 예정) | `CL-FLT-AOU-001`, `CL-LNS-AOU-002~004` | [EXP-05 리포트](docs/benchmarks/2026-12-23-04-exp05-v1-2-async-evidence-fault.md) |
| `NFR-06` | 관측성·진화 추적 (자동 기록 + 거버넌스 + 인덱싱) | `Phase 0~v2.0` | **스캐폴딩·CI 완료** (`Tempo`/Grafana 자동 프로비저닝 `EXP-10` 예정) | `CL-SHR-CFG-003`, `CL-SHR-AIN-002`, `CL-SHR-API-001` | [ci.yml](.github/workflows/ci.yml) · [회고 문서](docs/architecture/DECISION_RETROSPECTIVE.md) |
| `NFR-07` | 저작권 컴플라이언스 (OA 전용·단문 스니펫·S2 표기) | `v1.0~v2.2` | **검증 완료** (`Evidence Jump` 600/300/300/총1200·`URI` 검증·S2 `utm_source=api` 푸터/README) | `CL-LNS-DOM-004/006/008`, `CL-LNS-CMP-002`, `CL-SHR-CMP-004` | [Gate #2 감사](docs/audits/2026-12-28-02-stage3-v2-2-zero-trust-gate2.md) · [개발 일지](docs/devlog/2026-12-28-01-stage3-v2-2-graph-deepening-evidence-jump.md) |
| `NFR-08` | 대규모 실데이터 확장성 (`100K~500K`) | `v2.1` | **`v2.1` 실측 완료** (`halfvec 915MB`/`2.76×`, `relaxed_order 10/10`, MV `0.131ms`, `FWD hit -96.5%`) | `CL-PPR-SQL-005`, `CL-PPR-AOU-003/005`, `CL-PPR-APP-003`, `CL-PPR-AIN-004` | [ADR-010](docs/adr/010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md) · [EXP-08 리포트](docs/benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md) |
| `NFR-09` | 단건 유입 보안 (OWASP API7 SSRF 방어) | `v2.3` | **검증 완료** (허용 호스트 화이트리스트, IPv4/IPv6 전환 대역 차단, `Redirect.NEVER`, 5 MiB/`tooLarge` 가드) | `CL-SHR-DOM-004`, `CL-ING-AOU-017` | [CP1 감사](docs/audits/2026-12-28-03-stage4-checkpoint1-backend.md) · [Gate #3 감사](docs/audits/2026-12-28-04-stage4-v2-3-zero-trust-gate3.md) |

---

## 4. 핵심 정량 실험 현황판 (`EXP-01` ~ `EXP-12`, `EXP-01B` 포함)

상세 규약 및 재현 패키지 구조: [EXPERIMENTS_MATRIX.md](docs/benchmarks/EXPERIMENTS_MATRIX.md)

| ID | 검증 영역 | Before → After 요약 | 대상 버전 | 상태 |
| --- | --- | --- | --- | --- |
| `EXP-01` | 다중 조건 필터 검색 | `ILIKE`·`OFFSET` → `GIN(pg_trgm/tsvector)` + 복합/부분 인덱스 + Keyset | `v1.0`→`v1.1` | **`v1.0` Baseline 실측 완료** (`2.202ms → 0.322ms`, `-85.4%`) |
| `EXP-01B` | 동료심사 Partial Index | 전체 인덱스 → `WHERE review_status IN ('VERIFIED_HIGH','PEER_REVIEWED')` | `Stage A` | **실측 완료** (FTS `-53.6%`, B-Tree `-50.0%`, `shared hit 556→253`) |
| `EXP-02` | 필터 프리셋 Dry-Run | 매 요청 정밀 `COUNT(*)` → Filter AST + 해시 캐시 + `statement_timeout` + 상한/근사 집계 | `v1.1` | **실측 완료** (`5.133→0.801ms`, GIN `0.567ms`, Redis `4.310ms`) |
| `EXP-03` | 인용 의존성 트리 | 앱 재귀 N+1 → `WITH RECURSIVE ... CYCLE` + `LATERAL` + 양방향 커버링 인덱스 + Redis | `v1.1` | **실측 완료** (`124→1`쿼리, `17.56→1.03ms`, `hit=40`, `10.68KB`) |
| `EXP-04` | 동시성·콜드스타트 | 기본 설정 → HikariCP · Cloud Run 동시성 튜닝 (`k6` Ramp-up/Spike) | `v2.0` | **`v2.0` 실측 완료** (`p95 10.15→5.20ms`, Hikari 대기 `41.20→17.37ms`, 콜드스타트 `5.392s`) |
| `EXP-05` | AI 추천·저자 관점 | 동기 LLM 직결 → 질문 캐시 + JSON Schema + 폴백 + Outbox 배치 (`prompt_version`) | `v1.0`→`v1.2` | **실측 완료** (`265.49→12.62ms`, 중복 `0건`, DLQ/Lease 검증, 환각 `0건`) |
| `EXP-06` | 대량 데이터 적재 | 동등 단건 `INSERT` → 다중 행 `INSERT ... RETURNING` + 멱등 Upsert | `v1.0`→`Stage A` | **실측 완료** (`721ms → 186ms`, **3.88×**, `replay_dupes=0`) |
| `EXP-07` | 하이브리드 의미 검색 | `tsvector` 단독 → `pgvector`(`Gemini Embedding 2`) + `tsvector` RRF | `v2.0` | **`v2.0` 실측 완료** (`Recall/MRR 0.000→1.000`, HNSW `hit 4,629→534`, `0.331ms`) |
| `EXP-08` | 50만 편 스케일업 & `pgvector 1.0` | `10K→50K→100K→250K→500K` · `halfvec` · `iterative_scan` · MV · bloat | `v2.1` | **`v2.1` 실측 완료** (`halfvec 1,830→915MB`, MV `199.2→0.131ms`, `fwci>=50` `1→10/10`, `FWD` `hit -96.5%`) |
| `EXP-09` | LLMOps 회귀 · Batch · 3계층 캐시 | Promptfoo Golden-20 · Batch 50% · 시맨틱 캐시 오탐률(FPR) | `v2.4` | `Stage 5 예정` |
| `EXP-10` | 카오스 복원력 · 관측성 MTTR | Toxiproxy 4대 장애 · Outbox Span Links · Tempo/Grafana | `v2.5` | `Stage 6 예정` |
| `EXP-11` | 다중 레플리카 · Outbox vs Streams | Nginx 2레플리카 A/B · SSE `Last-Event-ID` 무손실 Failover | `v2.6` | `Stage 7 예정` |
| `EXP-12` | Playwright E2E · `512MB` · \$0 배포 | 로컬 5대 E2E · AppCDS `512MB` · AWS Terraform IaC + *(선택)* \$0 실배포 | `v3.0` | `로컬 E2E·IaC 예정` (`ADR-017`) |

---

## 5. 아키텍처 의사결정 기록 (`ADR-001` ~ `ADR-017`)

| ADR | 제목 | 상태 | 전환 임계점 요약 |
| --- | --- | --- | --- |
| [ADR-001](docs/adr/001-single-postgresql-unified-store.md) | 단일 PostgreSQL 16 통합 저장소 우선 채택 | `Accepted` | 5만 편+ `p95 > 500ms`(Neo4j) / `> 200ms`(OpenSearch) |
| [ADR-002](docs/adr/002-academic-api-acl-batch-and-idempotent-ingestion.md) | 학술 API ACL·Batch Coalescing·JDBC Batch/`COPY` 멱등 적재 | `Accepted` | 일 50만 행+ 또는 배치 30분+ 시 스테이징 워커 분리 |
| [ADR-003](docs/adr/003-outbox-async-author-lens-separation.md) | Transactional Outbox 저자 관점 비동기 분리 및 `prompt_version` | `Accepted` | Outbox 폴링 지연 `> 5s` 시 Redis Streams/RabbitMQ 이관 |
| [ADR-004](docs/adr/004-short-lock-lease-and-budget-guard.md) | Short-Lock + DB Lease · 일 \$0.95 예산 가드 · 스탬피드 방어 | `Accepted` | 다중 리전/샤딩 분리 또는 비용 임계 초과 시 재검토 |
| [ADR-005](docs/adr/005-sentence-anchor-evidence-verification.md) | 문장 ID 앵커링 + 정규화 매칭($\ge 0.90$) 근거 검증 · OA 준수 | `Accepted` | 다국어/수식 논문 확대 시 Nougat/Marker FastAPI 분리 |
| [ADR-006](docs/adr/006-filter-ast-and-dryrun-precision-tradeoff.md) | 화이트리스트 Filter AST 및 Dry-Run 정밀도 vs 지연 트레이드오프 | `Accepted` | 50만 편+ 패싯 집계 `p95 > 200ms` 시 MV/OpenSearch 검토 |
| [ADR-007](docs/adr/007-hub-and-spoke-domain-enrichment-and-local-catalogs.md) | Hub-and-Spoke 분야별 보강 및 로컬 권위 사전 채택 | `Accepted` | 일 보강 5만 건+·배치 30분+ 시 `dblp.xml.gz`/S3 스냅샷 전환 |
| [ADR-008](docs/adr/008-soft-classification-peer-review-and-partial-index.md) | 프리프린트 Soft Classification · 다중 신호 동료심사 · Partial Index | `Accepted` | 프리프린트 70%+ 쓰기 부하 시 상태별 파티셔닝 검토 |
| [ADR-009](docs/adr/009-pgvector-rrf-hybrid-search-and-cloudrun-sizing.md) | 단일 PostgreSQL `pgvector` Partial HNSW + RRF · Cloud Run 사이징 | `Accepted` | 50만 편+·HNSW > 1.5 GiB·p95 > 200ms 시 전용 벡터 DB 분리 |
| [ADR-010](docs/adr/010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md) | `pgvector` `halfvec(768)` · `iterative_scan` · `Materialized View` | `Accepted` | `halfvec >= 2 GiB` / `ef_search=200` `p95 > 100ms` 시 벡터 DB 재검토 |
| [ADR-011](docs/adr/011-openalex-s3-duckdb-etl-and-zero-downtime-flyway.md) | OpenAlex S3 DuckDB ETL · `COPY` 적재 · 무중단 Flyway · `1.0.0-trixie` 고정 | `Accepted` | 일 100만 행+ 또는 배치 30분 초과 시 별도 ETL 워커 분리 |
| `ADR-012` | Promptfoo Golden-20 CI · Batch API · 3계층 LLM 캐시 | `Planned` | 시맨틱 캐시 오탐률 `> 0.5%` 시 3계층 비활성화 (`v2.4`) |
| `ADR-013` | SSE(`SseEmitter`) vs WebSocket 선택 및 6대 운영 방어 | `Planned` | 양방향 필요 시에만 WebSocket 도입 (`v2.4`) |
| `ADR-014` | Outbox W3C Span Links · DLQ 재처리 · OWASP API Top 10 | `Planned` | 보안 감사 실패 0건 유지 (`v2.5`) |
| `ADR-015` | 다중 레플리카 Outbox vs Redis Streams Consumer Group | `Planned` | `EXP-11` A/B 실측 우위 전략 채택 (`v2.6`) |
| `ADR-016` | Read-Only CiteLens MCP 서버 경계 및 컴플라이언스 | `Planned` | 외부 에이전트 쓰기/관리 도구 개방 금지 (`v2.6`) |
| [ADR-017](docs/adr/017-zero-cost-finops-cloud-neutral-deployment.md) | \$0/월 FinOps 클라우드 중립 배포 전략 (AWS Free Plan · 무카드 \$0 · 로컬 검증) | `Accepted` | MAU > 1,000 / Neon > 1 GB / Upstash > 50만 cmd 시 재검토 |

---

## 6. 에이전트 작업 과정 타임라인 (최신순)

### [30차] 2026-12-28 — `Stage 4 (v2.3)` Diff Lens · 저자 관점 진화 궤적 · 실시간 DOI/arXiv 유입 & Zero-Trust Gate #3 완료
- **무엇을 왜 했는가 (`FR-103`, `FR-403`, `FR-404`, `NFR-09`):** `V10` 비교/궤적 스키마, `Diff Lens` 5축 비교 매트릭스·합의/상충/연구 공백 종합, 저자 연대기 관점 변화 궤적(`AUTHOR_TRAJECTORY`), OWASP API7 SSRF 방어 기반 실시간 DOI/arXiv/OpenAlex 유입과 프론트엔드 워크벤치·OpenAPI `409 Conflict`·문서 카드·테스트·`README.md`를 완결하고 CP1(`23/23`)·Gate #3(`8/8`) 적대적 감사를 통과했다.
- **적용한 OOP 패턴·설계 선택과 이유:** 모든 Java `<=250줄`·TS/TSX `<=220줄` 및 `domain/` 순수 Java 21 경계를 준수했다. 분산 제어는 `sealed interface LockResult`(`Acquired`/`Busy`/`Unavailable`) + UUID/Lua 해제 락과 Redis Lua 월간 Gemini 예산 가드(장애 시 로컬 폴백 합성)로 구성했고, 단건 유입은 `SsrfUrlPolicy` + `SsrfSafeHttpClient`(`Redirect.NEVER`, `BoundedByteSubscriber`) + `pg_advisory_xact_lock` 직렬화로 경합 중복과 SSRF를 차단했다. Frontend는 `api/`·`hooks/`·`components/` 수직 분리 및 `useMemo`/`selectNonce`/이중 `AbortController`로 stale race를 제거했다.
- **변경 파일 및 코드 문서 링크:**
  - Backend CP1 (`154dc7d`): `V10` ([`CL-LNS-SQL-002`](docs/code-map/modules/lens/CL-LNS-SQL-002.md)), [`SsrfUrlPolicy`](docs/code-map/modules/shared/CL-SHR-DOM-004.md), [`SsrfSafeHttpClient`](docs/code-map/modules/ingestion/CL-ING-AOU-017.md), [`DiffLensComparison`](docs/code-map/modules/lens/CL-LNS-DOM-010.md), [`AuthorTrajectory`](docs/code-map/modules/lens/CL-LNS-DOM-011.md), [`RedisLensSingleFlightLockAdapter`](docs/code-map/modules/lens/CL-LNS-AOU-009.md), [`RedisGeminiBudgetGuardAdapter`](docs/code-map/modules/lens/CL-LNS-AOU-010.md)
  - Frontend CP2 (`85ee7dd` / `c7e833c`): [`PaperImportBar`](docs/code-map/modules/ingestion/CL-ING-CMP-001.md) (`MDL/API/HOK/CMP-001`), [`DiffLensPanel`](docs/code-map/modules/lens/CL-LNS-CMP-003.md) (`MDL/API-002`, `HOK-002`), [`AuthorTrajectoryPanel`](docs/code-map/modules/lens/CL-LNS-CMP-004.md) (`HOK-003`), [`App.tsx`](docs/code-map/modules/shared/CL-SHR-CMP-001.md), [`PaperSearchPanel`](docs/code-map/modules/paper/CL-PPR-CMP-001.md), [`openapi.yaml`](docs/api/openapi.yaml), [`README.md`](README.md)
  - 감사·일지: [CP1 감사 리포트](docs/audits/2026-12-28-03-stage4-checkpoint1-backend.md) · [Gate #3 감사 리포트](docs/audits/2026-12-28-04-stage4-v2-3-zero-trust-gate3.md) · [개발 일지](docs/devlog/2026-12-28-02-stage4-v2-3-diff-lens-trajectory-import.md)
- **연관 모듈 영향 범위:** `shared`·`paper`·`ingestion`·`lens` 수직 슬라이스, `docs/api/openapi.yaml`, `README.md` (총 **`285개`** 등록 컴포넌트).
- **세션 종료 리소스 정리 (`1141f07` 이후):** Gradle 8.11.1 데몬 2개 종료(`34923`/`46521` 해제, RAM `5.3Gi→4.5Gi used`, `Swap 0B`), 프로젝트 포트(`5173`/`8080`/`5432`/`6379`/`8070` 등) 및 Docker 컨테이너 `0개` 확인, `citelens_pg_data` 볼륨 보존 확인, 감사 원장 `[OK]`(`c7e833c`).
- **실행한 검증·테스트 결과:** Backend `clean bootJar test --no-daemon` (`SUITES=34 TESTS=173 FAIL=0 ERR=0`, `app.jar 66M`), `validate_code_rules.py --strict` (`285/285`, 0건), Frontend `typecheck`·`lint`·`test` (`18 files / 42 passed`)·`build` (`467.65 kB`, `755ms`), 적대적 감사 **`CP1 23/23` + `Gate #3 8/8` = `31/31` 해결(미해결 `0건`, `PASS`)**.
- **사용자 확인 포인트 및 다음 작업:** 실시간 DOI/arXiv 유입 바(`SSRF_BLOCKED` 안내 포함), 2~5편 Diff Lens 5축 비교/종합/일괄 큐잉, 저자 관점 진화 궤적(`204` 무소음·`stale`·재시도 UX)이 모두 통합되었습니다. 실사 확인 결과 테스트 파일 `53`개는 `34` 스위트 + `AbstractIntegrationTest` `1` + Vitest `18` 정상 집계이며, 예산 가드는 OpenAlex 일 \$0.95 + Gemini 월 \$9.50 병행 구현입니다. 다음 작업(`Stage 5 v2.4`) 시작 시 사전 정리 4건(`.vscode/settings.json` Java 21 고정, 섹션 7 `EXP-01~12`·`NFR-03` 일/월 병기 정리, `App.tsx` `useCompareBasket` 훅 분리, 로컬 DB `V9`·`V10` 라이브 스모크)을 일괄 선행한 뒤 `EXP-09`·Batch API·3계층 캐시·SSE 스트리밍(`ADR-012`, `ADR-013`)을 진행하기로 계획했습니다.

### [29차] 2026-12-28 — `Stage 3 (v2.2)` 그래프 심화 · 인용 문맥/입장 · SPC 주경로 · Evidence Jump 및 2단계 적대적 감사 완료
- **무엇을 왜 했는가 (`FR-303`, `FR-304`, `NFR-07`, `M-03`, `M-08`):** `V9` 인용 문맥·입장 저장 상한, S2 `/references`·`/citations` 보강, `MainPathAnalyzer` SPC 연속 주경로, Co-citation/Bibliographic Coupling 연관 논문, 1~3홉 철회 폭발 반경, `Evidence Jump` 전후 문맥 드로어, `App.tsx` 사전 분리 및 Semantic Scholar 필수 출처 고지를 구현하고 Checkpoint 1·2 양단 적대적 감사를 통과했다.
- **적용한 OOP 패턴·설계 선택과 이유:** 모든 Java `<=250줄`·TS/TSX `<=220줄` 상한과 `domain/` 순수 Java 21 경계를 유지했다. `JdbcRelatedWorksAdapter`/`JdbcRetractionImpactAdapter`는 `TransactionTemplate(REQUIRES_NEW)`으로 `57014` 롤백 후 `25P02` 없는 폴백을 보장하고, `IngestionConfig` 공유 S2 `CircuitBreaker`/`Bulkhead` 외부에서 Redis Lua Rate Limit을 획득해 로컬 대기가 CB를 열지 않도록 분리했다. `GlobalProblemExceptionHandler`는 `ResponseEntityExceptionHandler` 확장으로 Spring MVC 4xx를 보존했다.
- **변경 파일 및 코드 문서 링크:**
  - Backend: `V9__enrich_citation_contexts_stance_and_cocitation.sql` ([`CL-TRE-SQL-002`](docs/code-map/modules/dependencytree/CL-TRE-SQL-002.md)), [`MainPathAnalyzer`](docs/code-map/modules/dependencytree/CL-TRE-DOM-010.md), [`CitationContextSnippet`](docs/code-map/modules/dependencytree/CL-TRE-DOM-008.md), [`CitationStanceClassifier`](docs/code-map/modules/ingestion/CL-ING-DOM-004.md), [`SemanticScholarCitationContextAdapter`](docs/code-map/modules/ingestion/CL-ING-AOU-013.md), [`JdbcCitationEdgeContextAdapter`](docs/code-map/modules/ingestion/CL-ING-AOU-014.md), [`JdbcRelatedWorksAdapter`](docs/code-map/modules/dependencytree/CL-TRE-AOU-003.md), [`JdbcRetractionImpactAdapter`](docs/code-map/modules/dependencytree/CL-TRE-AOU-005.md), [`GlobalProblemExceptionHandler`](docs/code-map/modules/shared/CL-SHR-AIN-001.md), [`openapi.yaml`](docs/api/openapi.yaml) (`0.8.0-v2.2`)
  - Frontend & Docs: [`AppHeader`](docs/code-map/modules/shared/CL-SHR-CMP-003.md), [`AppFooter`](docs/code-map/modules/shared/CL-SHR-CMP-004.md), [`useUrlDeepLink`](docs/code-map/modules/shared/CL-SHR-HOK-003.md), [`TreeEdgeContextCard`](docs/code-map/modules/dependencytree/CL-TRE-CMP-004.md), [`RelatedWorksPanel`](docs/code-map/modules/dependencytree/CL-TRE-CMP-005.md), [`RetractionImpactPanel`](docs/code-map/modules/dependencytree/CL-TRE-CMP-006.md), [`EvidenceJumpDrawer`](docs/code-map/modules/lens/CL-LNS-CMP-002.md), [`README.md`](README.md)
  - 감사·일지: [CP1 감사 리포트](docs/audits/2026-12-28-01-stage3-checkpoint1-backend.md) · [Gate #2 감사 리포트](docs/audits/2026-12-28-02-stage3-v2-2-zero-trust-gate2.md) · [개발 일지](docs/devlog/2026-12-28-01-stage3-v2-2-graph-deepening-evidence-jump.md)
- **연관 모듈 영향 범위:** `dependencytree`·`ingestion`·`lens`·`shared` 수직 슬라이스 및 `docs/api/openapi.yaml` (총 `229개` 등록 컴포넌트). Redis 트리 캐시 키 `citelens:tree:v3:` 상향.
- **실행한 검증·테스트 결과:** `validate_code_rules.py --strict` (`229/229`, 0건), Backend `clean bootJar test --no-daemon` (`SUITES=29 TESTS=108 FAIL=0 ERR=0`, `app.jar` 66M), Frontend `typecheck`·`lint`·`test` (`15 files / 32 passed`)·`build` (`671ms`), 시크릿/H2 스캔 실제 유출 `0건`, 적대적 감사 **`CP1 28/28` + `Gate #2 8/8` = `36/36` 해결(미해결 `0건`)**.
- **사용자 확인 포인트 및 다음 작업:** `AppFooter`/`README.md`의 Semantic Scholar 귀속 링크(`utm_source=api`)와 `Evidence Jump` 전후 문맥 드로어, 주경로(SPC) 강조·인용 문맥 카드·연관 논문·철회 영향 반경 UI가 완성됐습니다. 다음은 `Stage 4 (v2.3)` 및 로컬 `citelens` DB `V9` 적용 후 라이브 보강 스모크 테스트입니다.

### [2026-12-27 (28차)] 주기적 전면 불신(`Assume-Broken`) 적대적 감사 정책 · 추적기 · 훅 · CI 구축 및 자체 감사(`18/18` 수정)
- **무엇을 왜 했는가:** 변동된 모든 코드·SQL·설정·계약·문서를 "신뢰할 수 없고 결함이 숨어 있다"는 전제로 주기적으로 반증·실증하도록 상시 거버넌스 규칙·스킬·원장 추적기·훅·CI 게이트를 구축함 (`NFR-06`).
- **적용한 설계·도구:**
  - `.agents/skills/adversarial-audit/` (`SKILL.md`, `audit-report-template.md`, `audit_tracker.py`): 직전 감사 커밋 이후 100% Diff 범위(`scope`), 원장 검증(`--validate-ledger` fail-closed), 원자적 기록(`record`), 임계점(`커밋 3 / 파일 6 / 줄 250 / 고위험 1`) 자동 감지.
  - `.agents/rules/zero-trust-stage-audit.md`, `GEMINI.md`, `session_start_hook.py`, `stop_hook.py`, `.githooks/pre-commit`, `.github/workflows/ci.yml`(`fetch-depth: 0`) 연동.
- **변경 파일 및 문서 링크:** [`zero-trust-stage-audit.md`](.agents/rules/zero-trust-stage-audit.md), [`adversarial-audit/SKILL.md`](.agents/skills/adversarial-audit/SKILL.md), [`audit_tracker.py`](.agents/skills/adversarial-audit/scripts/audit_tracker.py), [`AUDIT_LEDGER.json`](docs/audits/AUDIT_LEDGER.json), [`감사 리포트 27-01`](docs/audits/2026-12-27-01-periodic-adversarial-audit-policy.md), [개발 일지 27-01](docs/devlog/2026-12-27-01-periodic-adversarial-audit-governance.md)
- **연관 모듈 영향 범위:** 거버넌스·훅·CI·감사 원장 전용(프로덕션 Java/TS/SQL 변경 `0줄`).
- **검증 결과 (자체 도그푸딩 감사):** 독립 읽기 전용 서브에이전트 반증 감사 + 자체 회귀 테스트로 결함 **`18건`(`F-01`~`F-18`)** 식별·전량 수정(`8b75333`, 미해결 `0건`) · `18종` 적대적 검증 통과 · `validate_code_rules.py --strict` **`192/192` 위반 `0건`** · `index_codebase.py --check` 통과.
- **사용자 확인 포인트 및 다음 작업:** 다음 **`Stage 3 (v2.2)`** 구현부터 `audit_tracker.py`가 고위험 경로(`V9`, 어댑터 등) 및 누적 변경량을 자동 감지해 주기적 적대적 감사를 강제함.

### [2026-12-26 (27차)] `v2.1` 런타임 안전성·분산 상태·ADR 정합성 4대 결함 수정 및 거버넌스 보강
- **무엇을 왜 했는가:** `v2.1` 코드 실사에서 식별된 4대 결함(`JdbcFilterDryRunAdapter` `25P02` 위험, `JdbcAnalysisJobOutboxAdapter` 고아 `PENDING` 방치, `DailyBudgetTracker` 인메모리 주 저장소, Redis 락 고정 `"1"`/무조건 `delete`)을 수정하고 재발 방지 규칙·정적 가드를 반영함 (`FR-202`, `FR-501`, `FR-502`, `NFR-01`, `NFR-03`, `NFR-05`).
- **적용한 OOP 패턴·설계 선택:**
  - `DryRunPaperRowMapper`(`CL-FLT-AOU-004`) 분리 + `TransactionTemplate(readOnly=true, REQUIRES_NEW)`로 `57014` 롤백 경계 분리 (`JdbcFilterDryRunAdapter` `244/250줄`)
  - `recoverExpiredLeases()`에 60초 임계 고아 `PENDING` + `NOT EXISTS READY` 회수 조건 추가 (`231/250줄`)
  - `ExternalBudgetGuardPort`(`CL-ING-POU-005`) + `RedisDailyBudgetGuardAdapter`(`CL-ING-AOU-012`) Lua 원자 스크립트(`citelens:budget:{source}:{yyyyMMdd}`, `EXPIRE 48h`) + `DailyBudgetTracker` 폴백 합성
  - `JobShortLockPort`/`FilterAssistCachePort` UUID 소유자 토큰(`Optional<String>`) + Lua `GET == ARGV[1]`/`DEL` 원자 해제
  - `.agents/rules/runtime-safety-and-resilience.md` 신설, `zero-trust-stage-audit.md` 9대 확장, `validate_code_rules.py` 정적 가드(`UNSAFE_REDIS_LOCK_DELETE`, `TRANSACTIONAL_DATA_ACCESS_CATCH`) 추가
- **변경 파일 및 코드 문서 링크:** `CL-FLT-AOU-002/003/004`, `CL-FLT-POU-003`, `CL-FLT-APP-001`, `CL-JOB-AOU-001/002`, `CL-JOB-POU-002`, `CL-JOB-APP-001`, `CL-ING-DOM-002`, `CL-ING-POU-005`, `CL-ING-AOU-002/012`, [`runtime-safety-and-resilience.md`](.agents/rules/runtime-safety-and-resilience.md), [`zero-trust-stage-audit.md`](.agents/rules/zero-trust-stage-audit.md), [`DECISION_RETROSPECTIVE.md`](docs/architecture/DECISION_RETROSPECTIVE.md) (`사례 7`), [개발 일지 26-01](docs/devlog/2026-12-26-01-v2-1-runtime-safety-audit-fixes.md)
- **연관 모듈 영향 범위:** `filterassist`(Dry-Run 트랜잭션·스탬피드 락), `analysisjob`(고아 `PENDING` 회수·Short-Lock), `ingestion`(분산 예산 가드·OpenAlex 어댑터), 거버넌스 규칙·검증기.
- **검증 결과:** 거버넌스 **`192/192` 위반 `0건` / 드리프트 `0건`** · 정적 가드 자체 회귀 **`5/5` 기대 일치** · Backend `clean bootJar test --no-daemon` **`25 suites / 93 tests` (`fail=0`, `err=0`, `app.jar 66M`)** (신규 `Testcontainers` 실장애 회귀 6건 전부 통과).
- **사용자 확인 포인트 및 다음 작업:** 다음 단계는 **`Stage 3 (v2.2)`** — `App.tsx` 사전 분리, `V9` 인용 문맥·입장, `MainPath` (SPC), `RelatedWorks`, `RetractionBlastRadius`, Evidence Jump Drawer.

### [2026-12-24 (26차)] 문서 톤·단계 표기 표준화 (`Week` → `Stage`, 자연스러운 기술 프로젝트 서술)
- **무엇을 왜 했는가:** 사용자 피드백에 따라 시간 의존적 라벨(`Week N`, `주차`, `N주`)을 마일스톤 단계(`Stage 1`~`8`)로 일원화하고, 특정 평가·지원 목적을 노골적으로 드러내는 문구 및 타 프로젝트 비교 표현을 제거해 자연스러운 기술 문서 어조로 통일함.
- **적용한 설계·규칙 갱신:** `docs/interview/` → `docs/architecture/`, `portfolio-evidence-and-perf.md` → `engineering-evidence-and-perf.md`(규약 섹션 5 추가), `GEMINI.md` 상시 규칙 반영, `devlog 08`/`10` 파일명 정비 및 전 문서 상대 링크 100% 갱신.
- **변경 파일 및 문서 링크:** [`README.md`](README.md), [`GEMINI.md`](GEMINI.md), [`engineering-evidence-and-perf.md`](.agents/rules/engineering-evidence-and-perf.md), [`DECISION_RETROSPECTIVE.md`](docs/architecture/DECISION_RETROSPECTIVE.md), [`프로젝트기획.md`](docs/프로젝트기획.md), [`V2_1_TO_V3_0_ENGINEERING_MARGINS.md`](docs/specs/V2_1_TO_V3_0_ENGINEERING_MARGINS.md), `ADR-001/003/009/010/011/017`, `EXPERIMENTS_MATRIX.md`, `CL-PPR-*.md`, `devlog` 전반.
- **연관 모듈 영향 범위:** 문서·규칙 전용(프로덕션 코드 변경 `0줄`).
- **다음 작업:** **`Stage 3 (v2.2)`** — `V9` 인용 문맥·스탠스, `MainPathAnalyzer`(SPC), `RelatedWorks`, `RetractionBlastRadius`, Evidence Jump Drawer, `App.tsx` 사전 분리.

### [2026-12-24 (25차)] `CiteLens v2.1 (Stage 2)` 완료 · Zero-Trust Audit #1 통과 — `V8` `halfvec(768)` · `relaxed_order` · MV 리프레시 API · `500K` `EXP-08` 실측
- **무엇을 왜 했는가:** `M-01`/`M-02` 설계 마진에 따라 `V8` 비-트랜잭션 컷오버, `JdbcPaperVectorSearchAdapter` 트랜잭션 내 `relaxed_order` 강제, `POST /api/v1/admin/views/refresh`(Advisory Lock), Neon Free 데모 서브셋 스크립트를 구현하고 실제 OpenAlex S3 **500,000편** `EXP-08` 벤치마크 및 `ADR-010`·`ADR-001/006/009` 보정을 완결함.
- **적용한 OOP 패턴·설계 선택:** Flyway 10 `transactional-lock=false` + `.sql.conf`(`executeInTransaction=false`), MV 리프레시 1 UseCase = 1 Handler 수직 슬라이스(`CL-PPR-PIN-003/POU-004/AOU-005/APP-003/AIN-004`), 단일 커넥션 `pg_try_advisory_lock`(`409 Conflict`), DuckDB `v2.0.1` `lambda x:` 슬림 투영 + `--order-by-citations --max-refs 0` (`45.568s → 1.895s`, **24.0×**).
- **변경 파일 및 코드 문서 링크:** [`V8`](backend/src/main/resources/db/migration/V8__halfvec_hnsw_and_facet_materialized_views.sql) (`CL-PPR-SQL-005`), `CL-PPR-AOU-003/005`, `CL-PPR-PIN-003`, `CL-PPR-POU-004`, `CL-PPR-APP-003`, `CL-PPR-AIN-004`, [`openapi.yaml`](docs/api/openapi.yaml), [`scripts/etl/*`](scripts/etl/), [`EXP-08 리포트`](docs/benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md), [`ADR-010`](docs/adr/010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md), [개발 일지 10](docs/devlog/2026-12-24-10-v2-1-stage2-exp08-500k-halfvec-mv.md)
- **연관 모듈 영향 범위:** `paper`(`V8`, 벡터 조회, MV 리프레시 API), `shared`(`ErrorCode.CONFLICT`), `dependencytree`(`FORWARD` 역방향 Top-M 인덱스 혜택), ETL/벤치마크.
- **검증 결과 (Zero-Trust Audit #1):** 거버넌스 **`189/189`** (`0` 위반/`0` 드리프트) · Backend `clean bootJar test` **`87/87` (`app.jar 66M`)** · Frontend **`18/18` (`build` 통과)** · ETL **`3/3`** · `500K` 코퍼스 **`95.33%` 동료심사 / `1,665,759` 간선 / `0` 고아 / `in-degree 3,150` / `indisvalid=0`** · `halfvec` **`1,829.86→915.02 MB` (`-50.0%`, `2.76×`)** · `fwci>=50` **`1/10 → 10/10` (`Recall 0.10→0.90`)** · `FORWARD` **`29.116→19.925ms` (`hit -96.5%`)** · `MV` **`199.179→0.131ms` (`1,520.5×`)** · `citelens` 데모 DB **`333|333|3` 보존**(`citelens_pg_data` 유지, `19G` 원시 Parquet 캐시 회수).
- **사용자 확인 포인트 및 다음 작업:** `bit(768)`는 희소/고첨도 벡터 분포에서 `Recall@10=0.04`로 붕괴함을 실측해 `halfvec(768)`을 기본값으로 확정함. 다음 단계는 **`Stage 3 (v2.2)`** — `V9` 인용 문맥·스탠스, `MainPath` (SPC), `RelatedWorks`, `RetractionBlastRadius`, Evidence Jump Drawer, `App.tsx` 사전 분리.

### [2026-12-24 (24차)] 구현 전 프리모템 감사 완료 — `M-01~M-12` 설계 마진 마스터 규격 고정 (`프로젝트기획.md v0.6`)
- **무엇을 왜 했는가:** `Stage 2~8` 구현 중 충돌·재작업·의사결정 모호성을 줄이기 위해 실제 코드(`JdbcPaperVectorSearchAdapter`, `JdbcCitationSubgraphAdapter`, `JdbcAnalysisJobOutboxAdapter`, `OutboxPollingScheduler`, `App.tsx`, `V2/V3/V4`, `validate_code_rules.py`)를 전수 실사하고 **12대 잠재 지뢰와 고정 마진(`M-01`~`M-12`)**을 명문화함.
- **적용한 OOP 패턴·설계 선택:** 단일 진실 공급원([`V2_1_TO_V3_0_ENGINEERING_MARGINS.md`](docs/specs/V2_1_TO_V3_0_ENGINEERING_MARGINS.md))에 `SET LOCAL` 트랜잭션 경계, Flyway 10 `transactional-lock=false` + `.sql.conf`, `FORWARD` 역방향 Top-M 인덱스, `NFR-07` Evidence Jump 상한(`<=4문장 / <=1,200자`), `on-demand` SSE `Semaphore(4)`, `fencing_token` DLQ 재처리, Spring Security `X-Admin-Api-Key` 호환, 임계 파일 분리 맵(`App.tsx 174줄`, `JdbcAnalysisJobOutboxAdapter 221줄`, `JdbcPaperLensAdapter 219줄`), 비로그인 서명 토큰 워크스페이스, `512MB` AppCDS JVM 프로필을 동결함.
- **변경 파일 및 코드 문서 링크:** [`V2_1_TO_V3_0_ENGINEERING_MARGINS.md`](docs/specs/V2_1_TO_V3_0_ENGINEERING_MARGINS.md), [`프로젝트기획.md`](docs/프로젝트기획.md) (`v0.6`), [`EXPERIMENTS_MATRIX.md`](docs/benchmarks/EXPERIMENTS_MATRIX.md), [`DECISION_RETROSPECTIVE.md`](docs/architecture/DECISION_RETROSPECTIVE.md) (`사례 6`), [개발 일지 09](docs/devlog/2026-12-24-09-v2-1-alpha-s3-etl-and-pgvector-100.md)
- **연관 모듈 영향 범위:** 문서·설계 규격 전용(코드 변경 `0줄`).
- **검증 결과:** 상대 링크 **`226/226` 정상**, `CL-*` ID **`22개`(기존 `10`·신규 예정 `12`) 일치**, 시크릿 패턴 **`0건`**, 거버넌스 **`183/183`**(`validate_code_rules.py --strict`, `index_codebase.py --check` 통과).
- **사용자 확인 포인트 및 다음 작업:** 이제 의사결정 모호성 없이 **`Stage 2 (v2.1`: `V8` + `halfvec`/`iterative_scan`/MV + `500K` `EXP-08` + `export_demo_subset.sh`)** 구현 착수 가능.

### [2026-12-24 (23차)] 기획 조정 — \$0/월 FinOps 클라우드 중립 배포 전략(`ADR-017`) 및 AWS vs GCP 비교 반영
- **무엇을 왜 했는가:** 예산 제약(\$0) 하에서 월 \$35~90+ 과금 위험이 있는 Cloud SQL/Memorystore 구성을 배제하고, **AWS Free Plan(`6개월 \$100~200`, 자동 과금 차단)** 및 **무카드 영구 \$0 스택**으로 `GCP`/`AWS` 이중 클라우드 이식성을 확보하도록 `Stage 2~8` 기획을 선제 조정함.
- **적용한 OOP 패턴·설계 선택:** 코드 구현 전 문서 계층에서 `export_demo_subset.sh`(3K~5K편 `~150~250MB`), `dispatch-mode=poll|on-demand`, `application-prod-free.yml`(`rediss://`/`sslmode=require`/`Hikari min-idle=0`), `infra/aws-terraform/` IaC(App Runner 신규 중단·NAT Gateway 과금 함정 회피), `512MB` AppCDS JVM 프로필을 확정함.
- **변경 파일 및 코드 문서 링크:** [`ADR-017`](docs/adr/017-zero-cost-finops-cloud-neutral-deployment.md), [`프로젝트기획.md`](docs/프로젝트기획.md), [`EXPERIMENTS_MATRIX.md`](docs/benchmarks/EXPERIMENTS_MATRIX.md), [`infra/cloudrun/README.md`](infra/cloudrun/README.md), [개발 일지 09](docs/devlog/2026-12-24-09-v2-1-alpha-s3-etl-and-pgvector-100.md)
- **연관 모듈 영향 범위:** 문서 전용(코드 변경 `0줄`).
- **검증 결과:** 거버넌스 검사 통과(`validate_code_rules.py --strict`, `index_codebase.py --check`).
- **사용자 확인 포인트 및 다음 작업:** 조정된 \$0 배포·AWS/GCP 전략 확인 후 승인 시 **`Stage 2 (v2.1`: `V8` `halfvec`·`iterative_scan`·MV & 50만 편 `EXP-08`)** 착수.

### [2026-12-24 (22차)] `v2.1-alpha (Stage 1)` 완료 — 단계별 확장 기획 동기화 · `pgvector 1.0.0-pg16-trixie` 고정 · `V7` · OpenAlex S3 DuckDB ETL & `COPY` 멱등 실측
- **무엇을 왜 했는가:** 고도화 전략을 반영해 `Stage 1~7 (500K 풀 스케일업, Track C 클라우드 배포 보류)`로 기획을 확장하고, REST \$1/일·1 RPS 한계를 우회할 OpenAlex S3 Parquet DuckDB 선택 추출 + PostgreSQL `COPY` 파이프라인과 저자·병합·증분 워터마크 스키마(`V7`)를 구축함.
- **적용한 OOP 패턴·설계 선택:** `citelens` 데모 DB(333편) 오염 방지를 위해 로더 기본 대상을 `citelens_scale`로 격리, `merge_staging.sql`에서 `nextval()` 선할당 명시 매핑으로 `RETURNING` 순서 의존성 제거, `updated_date` 누락 함정에 대비해 `METADATA`/`METRICS_ONLY` 워터마크 분리. 기존 볼륨(`vector 1.0.0 / glibc 2.41`)과 `0.8.4-pg16`(Bookworm `glibc 2.36`) 충돌을 실사로 포착해 **`pgvector/pgvector:1.0.0-pg16-trixie`**로 고정하고 `V7`을 버전 비교 `DO $$` 가드로 보호함.
- **변경 파일 및 코드 문서 링크:** [`.antigravityignore`](.antigravityignore), [`.gitignore`](.gitignore), [`docker-compose.yml`](docker-compose.yml), [`docker-compose.cloud-sizing.yml`](docker-compose.cloud-sizing.yml), [`V7`](backend/src/main/resources/db/migration/V7__add_authors_redirects_and_sync_watermarks.sql) ([`CL-PPR-SQL-004`](docs/code-map/modules/paper/CL-PPR-SQL-004.md)), [`scripts/etl/*`](scripts/etl/), [`프로젝트기획.md`](docs/프로젝트기획.md), [`EXPERIMENTS_MATRIX.md`](docs/benchmarks/EXPERIMENTS_MATRIX.md), [`ADR-011`](docs/adr/011-openalex-s3-duckdb-etl-and-zero-downtime-flyway.md), [`DECISION_RETROSPECTIVE.md`](docs/architecture/DECISION_RETROSPECTIVE.md), [개발 일지 09](docs/devlog/2026-12-24-09-v2-1-alpha-s3-etl-and-pgvector-100.md)
- **연관 모듈 영향 범위:** `paper` 마이그레이션(`V7`), 테스트 컨테이너 설정(`AbstractIntegrationTest`, `FlywayMigrationIntegrationTest`), ETL 스크립트, 기획·거버넌스 문서. 기존 Java/TS 프로덕션 로직 변경 `0줄`.
- **검증 결과:** 거버넌스 **`183/183`** · Backend **`24 suites / 84 passed` (`31s`)** · Frontend **`8 files / 18 passed` (`1.30s`)** · ETL 오프라인 테스트 **`2/2 passed` (`0.247s`)** · `citelens` 데모 DB 경고 **`0건`**(`vector 1.0.0`, `/dev/shm 2.0G`, `333편` 보존) · 실 OpenAlex S3 추출 **`5,000편 / 45.568s`** · `COPY` 1차 **`2,973ms`** → 2차 재실행 **`1,302ms`**(`replay_dupes=0`, `orphan_edges=0`) · `metrics-only` 500건 **`492ms`**.
- **사용자 확인 포인트 및 다음 작업:** 다음 단계는 **`Stage 2 (v2.1)`** — `V8` 비-트랜잭션 `halfvec(768)` HNSW + `Materialized View`, `hnsw.iterative_scan=relaxed_order`, `10K → 500K` **`EXP-08`** 실측 및 `ADR-010` 확정.

### [2026-12-24 (21차)] Track B 완료 및 세션 종료 — `README.md` 마감 · 실행 서비스 정상 종료 (`citelens_pg_data` 보존)
- **무엇을 왜 했는가:** 사용자가 정한 **A → D → B** 순서를 완결하기 위해 [`README.md`](README.md)의 오래된 지표(`166개`)를 최신 실측 수치(`182개`, Backend `84/84`, Frontend `18/18`, 실데이터 `333편`/`S2 218편`/`HYBRID_RRF`)와 핵심 UI 워크플로우·백필 재현 명령으로 마감하고, 세션 종료 요청에 따라 Vite(`5173`) 및 Docker Compose `app` 스택을 볼륨 보존 상태로 종료함.
- **적용한 OOP 패턴·설계 선택:** 문서 변경만 포함하며 코드·인프라 변경 없음(클라우드 배포 Track C는 사용자 결정에 따라 보류). 종료 시 `-v` 플래그를 제외해 PostgreSQL 볼륨(`citelens_pg_data`)의 실데이터와 임베딩·관점 분석 결과를 그대로 보존함.
- **변경 파일 및 코드 문서 링크:** [`README.md`](README.md), [개발 일지 08](docs/devlog/2026-12-24-08-track-b-readme-finalization.md)
- **연관 모듈 영향 범위:** 문서 전용.
- **검증 결과:** 거버넌스 **`182/182`**, 시크릿 스캔 이상 없음, `docker ps` 실행 중 `0개`, `docker volume ls`에서 `citelens_pg_data` 유지 확인(`333편` / `1,256간선` / `S2 218편` / `embedding 333/333` / `paper_lenses 3건`).
- **사용자 확인 포인트 및 다음 작업:** 다음 세션 재시작 시 아래 2줄 실행 후 `http://localhost:5173` 접속(`docker compose --profile app up -d --wait` → `npm --prefix frontend run dev -- --port 5173`). 추후 공개 배포 시 Track C([`infra/cloudrun/README.md`](infra/cloudrun/README.md)) 진행.

### [2026-12-24 (20차)] Track D 완료 — UI 디자인 시스템(`citelens.css`) 및 전 패널 레이아웃·배지·반응형 폴리싱
- **무엇을 왜 했는가:** 인라인 스타일 중심 프로토타입 UI를 모던 학술 워크벤치 톤으로 통합 정리해 데모 시인성과 사용성을 높임(추가 CSS 프레임워크 없이 순수 CSS 변수 사용).
- **적용한 OOP 패턴·설계 선택:** 모든 `aria-label`·`role`·테스트 계약을 보존하고, 스타일 책임을 `frontend/src/styles/citelens.css`로 분리해 9개 컴포넌트 모두 220줄 상한 내 유지.
- **변경 파일 및 코드 문서 링크:** [`citelens.css`](frontend/src/styles/citelens.css), `main.tsx`, `App.tsx`, `FilterAssistPanel.tsx`, `PaperSearchFilters.tsx`, `PaperSearchPanel.tsx`, `PaperLensPanel.tsx`, `DependencyTreeGuide.tsx`, `TreeNodeInspector.tsx`, `DependencyTreePanel.tsx`, `ResearchNotebookPanel.tsx`, [개발 일지 07](docs/devlog/2026-12-24-07-track-d-ui-design-polishing.md)
- **연관 모듈 영향 범위:** `frontend` 스타일·레이아웃 계층(백엔드 변경 `0줄`).
- **검증 결과:** 거버넌스 **`182/182`**, `typecheck` · `eslint` · `vitest` **`8 files / 18 passed` (`1.19s`)**, `vite build` (`CSS 23.21 kB / gzip 4.56 kB`, `JS 435.26 kB`), 라이브 `http://localhost:5173/src/styles/citelens.css` 서빙 확인.
- **사용자 확인 포인트 및 다음 작업:** 이제 Track B(`README.md` 최종 문서 마감) 진행.

### [2026-12-24 (19차)] Track A 완료 — 60편+1홉 실데이터(333편·1,256간선) · `S2_API_KEY` 보강(218편) · `pgvector` 임베딩 백필(333/333)
- **무엇을 왜 했는가:** 데모 및 실제 하이브리드 RRF 검색 시연을 위해 4개 분야 60편 시드 + 1홉(`max-refs=5`)을 전수 적재하고, `POST /api/v1/admin/embeddings/backfill` 유스케이스 및 배치 스크립트로 실제 논문 333편 전체의 `gemini-embedding-2` (768d) 벡터를 백필함.
- **적용한 OOP 패턴·설계 선택:** `BackfillPaperEmbeddingsHandler`(`CL-PPR-APP-002`)는 외부 Gemini HTTP I/O 동안 `HikariCP` 커넥션을 점유하지 않도록 `@Transactional` 없이 구현하고, 컨트롤러(`CL-PPR-AIN-003`)는 `MANUAL_INGESTION_ENABLED` 토글로 운영 환경 오남용을 차단함.
- **변경 파일 및 코드 문서 링크:** `CL-PPR-PIN-002`, `CL-PPR-APP-002`, `CL-PPR-AIN-003`, `CL-PPR-POU-003`, `CL-PPR-AOU-002/003`, [`scripts/backfill-embeddings.sh`](scripts/backfill-embeddings.sh), [`openapi.yaml`](docs/api/openapi.yaml), [리포트 03](docs/benchmarks/2026-12-24-03-real-corpus-s2-and-hybrid-backfill.md), [개발 일지 06](docs/devlog/2026-12-24-06-track-a-60paper-s2-and-embedding-backfill.md)
- **연관 모듈 영향 범위:** `paper`(백필 포트·핸들러·어드민 컨트롤러·벡터 조회 어댑터), 운영 스크립트, OpenAPI 스펙.
- **검증 결과:** 거버넌스 **`182/182`**, Backend **`84/84 passed` (`ArchUnit 10/10`)**, DB **`333편 / 1,256간선 / S2 218편 / 임베딩 333/333 (failed=0)`**, `LEXICAL → HYBRID_RRF`: `0→5건`, `1→5건`, `2→5건`.
- **사용자 확인 포인트 및 다음 작업:** 이제 Track D(UI 디자인 폴리싱) → Track B(`README.md` 최종 마감) 순으로 진행.

### [2026-12-24 (18차)] 브라우저 테스트 피드백 수정 — `Maximum update depth` 무한 루프 차단 · Lens `allowEmpty=true`(`204`) · 미분석 분석 카드/자동 분석 토글
- **무엇을 왜 했는가:** 사용자 브라우저 테스트에서 발견된 `PaperLensPanel` ↔ `App` 무한 재렌더링 경고(`Maximum update depth exceeded`)를 근본 수정하고, 미분석 논문의 콘솔 `404` 노이즈를 `204 No Content`로 제거하는 동시에 즉시 분석 실행 액션 카드·선택형 자동 초록 분석 토글을 추가함.
- **적용한 OOP 패턴·설계 선택:** `GetPaperLensUseCase` 반환을 `Optional<PaperLens>`로 단순화하고 컨트롤러에서 `?allowEmpty=true` → `204`(기본 `404` 하위 호환 유지)로 분기. 무한 루프는 `researchNotebook.ts` 참조 안정성 no-op + `App.tsx` 개별 안정 콜백 + `PaperLensPanel` `lastNotifiedRef` + 회귀 테스트로 4중 차단함.
- **변경 파일 및 코드 문서 링크:** `CL-LNS-PIN-001`, `CL-LNS-APP-001`, `CL-LNS-AIN-003`, `CL-LNS-API-001`, `CL-LNS-HOK-001`, `CL-LNS-CMP-001`, `CL-SHR-API-001`, `CL-SHR-MDL-002`, `CL-SHR-CMP-001`, [`openapi.yaml`](docs/api/openapi.yaml), [개발 일지 05](docs/devlog/2026-12-24-05-preset-apply-notebook-export-and-tree-ux.md)
- **연관 모듈 영향 범위:** `lens`(조회 포트·컨트롤러·훅·UI), `shared`(HTTP `204` 헬퍼·노트 병합·`App.tsx`).
- **검증 결과:** `validate_code_rules.py --strict` · `--check` (**`179/179`**), Frontend **`8 files / 18 passed` (`1.19s`)**, `vite build` (`436.08 kB`), Backend **`83/83 passed` (`31s`, `ArchUnit 10/10`)**, `citelens-api` **`Healthy` (`6.3s`)**, 라이브 `/lens?allowEmpty=true` (미분석 `paper 99999` → **`204`**, 기본 → **`404`**, 분석 완료 `paper 4` → **`200`**; `paper 2, 4, 7` 저장 확인).
- **사용자 확인 포인트 및 다음 작업:** `http://localhost:5173` 새로고침 후 콘솔 경고 `0건`과 미분석 논문 액션 카드/`미분석 논문 자동 초록 분석` 토글 동작 확인.

### [2026-12-24 (17차)] 프리셋→검색 자동 적용 · 연구 노트(복사/다운로드) · 의존성 트리 가이드/인스펙터/양방향 탐색 · 라이브 Gemini E2E 실측
- **무엇을 왜 했는가:** 사용자 요청 3가지(`FR-201` 프리셋 조건을 `FR-101` 검색창에 그대로 적용, 열람/스크랩 필터 맥락 기록 및 복사/다운로드, `FR-301`/`302` 직관 가이드·노드 인스펙터·이전/이후 이동)를 구현하고, 크레딧 충전이 끝난 라이브 Gemini API 환경에서 `http://localhost:5173` 프록시 E2E 성능을 실측 기록함.
- **적용한 OOP 패턴·설계 선택:** 추가 DDL 없이 기존 `idx_citation_edges_reverse_covering` 인덱스로 `TreeDirection`(`BACKWARD`/`FORWARD`) 양방향 CTE 탐색을 확장(`v2` Redis 캐시 키 분리). `PaperSearchFilters` 분리로 220줄 상한 준수, `ResearchNotebook`은 `localStorage` + 순수 불변 모델/포맷터(Markdown·BibTeX·CSV BOM·JSON)로 모듈화. 트리 단일 클릭(인스펙터 포커스)과 더블클릭/버튼(중심 전환 + 히스토리 스택)을 분리.
- **변경 파일 및 코드 문서 링크:** 신규 `CL-TRE-DOM-006`, `CL-TRE-HOK-002`, `CL-TRE-CMP-002`, `CL-TRE-CMP-003`, `CL-PPR-CMP-002`, `CL-SHR-MDL-002`, `CL-SHR-MDL-003`, `CL-SHR-HOK-002`, `CL-SHR-CMP-002` 및 연관 컴포넌트·`openapi.yaml` 갱신 · [벤치마크 리포트](docs/benchmarks/2026-12-24-02-live-ui-browser-and-perf-report.md) · [개발 일지 05](docs/devlog/2026-12-24-05-preset-apply-notebook-export-and-tree-ux.md)
- **연관 모듈 영향 범위:** `dependencytree`(양방향 CTE·캐시 키·가이드·인스펙터·히스토리), `paper`·`filterassist`(프리셋→검색 적용), `lens`(관점 노트 병합·복사), `shared`(연구 노트 영속·내보내기·`App.tsx`).
- **검증 결과:**
  - 거버넌스·인덱스: `validate_code_rules.py --strict` · `--check` (**`179/179`**, 드리프트 `0건`)
  - Frontend: `typecheck` · `lint` · `vitest` **`8 files / 16 tests` (`1.19s`)** · `vite build` (`434.00 kB / gzip 141.81 kB`)
  - Backend: `clean bootJar test --no-daemon` **`82/82 통과`** (`32s`, `ArchUnit` `10/10`), `BACKWARD` CTE **`0.071 ms` (`shared hit=40`)**, `FORWARD` CTE **`0.118 ms` (`shared hit=50`)**
  - 라이브 Gemini E2E (`http://localhost:5173`): `FilterAssist` Cold `2,405.59 ms` → Warm **`21.57 ms`** (**111.5×**, `degraded=false`), 프리셋 검색 **`7.34 ms`**, `TREE-FORWARD` Cold `5.34 ms` → Warm **`3.27 ms`**, `Lens` **`4,142.12 ms`** (`DONE`, `1,873`/`943` 토큰, **5축 전원 검증 `omitted=[]`**)
  - 브라우저 서브에이전트: WSL2 Chrome `DevToolsActivePort` 부재로 `BLOCKED` (리포트에 사유·활성화 방법 명시)
- **사용자 확인 포인트 및 다음 작업:** `http://localhost:5173`에서 프리셋 적용, 연구 노트 복사/다운로드, 트리 인스펙터·이전/이후·후속 인용 전환, 5축 관점 결과를 직접 확인 가능. 캡처가 필요하면 Chrome `chrome://inspect/#remote-debugging` 활성화 후 재요청.

### [2026-12-24 (16차)] 로컬 UI 라이브 테스트 에러 5건 분석·해결 (React Flow `#004` · Lens `404` UX · Gemini `402` 원인 진단/전파 · OTLP 스팸/기동 크래시 · DBLP HTML 내성)
- **무엇을 왜 했는가:** 실제 AI 논문 10편 적재 후 `http://localhost:5173` UI 테스트 중 발생한 콘솔 오류(`lens 404`, `lens/jobs 502`, React Flow `#004`)와 라이브 로그 결함(Spring Boot 3.3.6 OTLP `endpoint: ""` 크래시·`Connection refused` 스팸, DBLP `text/html` `UnknownContentTypeException`) 5건을 일괄 분석·수정·재검증함.
- **적용한 OOP 패턴·설계 선택:** `Gemini*Adapter`는 `RestClientResponseException` HTTP 상태(`402`/`401`/`403`/`429`)를 키 비노출 로그와 조치 안내 메시지로 정제해 `lastErrorDetail`까지 전파(`ADR-005` 환각 금지 준수). Spring Boot 3.3.6 바이트코드(`OnPropertyCondition$Spec.isMatch`) 확인 결과 `endpoint: ""`가 조건을 통과하므로 기본값을 `false`로 변경해 OTLP Exporter만 차단(인프로세스 `traceId` 유지). `DblpEnrichmentAdapter`는 `String` 수신 + `{` 접두어 확인으로 HTML 응답을 무중단 스킵.
- **변경 파일 및 코드 문서 링크:** `CL-LNS-AOU-002`, `CL-FLT-AOU-001`, `CL-PPR-AOU-002`, `CL-JOB-APP-002`, `CL-JOB-AIN-001`, `CL-LNS-AIN-002`, `CL-ING-AOU-009`, `CL-TRE-CMP-001`, `CL-LNS-MDL-001`, `CL-LNS-HOK-001`, `CL-LNS-CMP-001`, `application.yml`, `application-test.yml`, `.env.example`, `infra/cloudrun/service.yaml`, [`openapi.yaml`](docs/api/openapi.yaml), [`API_KEYS_GUIDE.md`](docs/API_KEYS_GUIDE.md), [개발 일지 04](docs/devlog/2026-12-24-04-live-test-fixes-reactflow-gemini402-otlp-dblp.md)
- **연관 모듈 영향 범위:** `lens`(DTO·어댑터·훅·뷰), `analysisjob`(Outbox 로그·DTO), `filterassist`·`paper`(Gemini 로그), `ingestion`(DBLP 파싱), `dependencytree`(React Flow 레이아웃), `shared`·인프라(`OTEL_TRACING_ENDPOINT=false`).
- **검증 결과:**
  - 거버넌스·인덱스: `validate_code_rules.py --strict` · `--check` (**`170/170`**, 드리프트 `0건`), `.env.example` 누락 **`0건`**
  - Frontend: `typecheck` · `lint` · `vitest` **`6 files / 13 tests` (`1.07s`)** · `vite build` (`403.92 kB / gzip 132.41 kB`)
  - Backend: `clean bootJar test --no-daemon` **`81/81 통과`** (`30s`, `ArchUnit` `10/10`)
  - 라이브 E2E: `citelens-api` **`Healthy` (`5.8s`, OTLP 크래시/스팸 `0건`)**, `readiness` `UP`, `lens 404` + 유효 `traceId`, `lens/jobs 502` (`402` 상세·키 비노출), `dependency-tree 200`, `filter-assist/preview` `degradedMode: true`, `ingest-seed.sh` `10/10` (DBLP `UnknownContentTypeException` `0건`), Vite `http://localhost:5173` 프록시 `200 OK`
- **사용자 확인 포인트 및 다음 작업:** 현재 `GEMINI_API_KEY`가 Google AI Studio **`HTTP 402 Payment Required` (`Your prepayment credits are depleted`)** 상태이므로 Billing에서 크레딧 충전/결제 연결 복구 후 `http://localhost:5173`에서 바로 Lens 분석 재시도(코드 수정·재배포 불필요). 로컬 `.env`의 `OTEL_TRACING_ENDPOINT=false` 반영 권장.

### [2026-12-24 (15차)] 실제 AI 논문 60편 수동 적재 엔드포인트(`POST /api/v1/admin/ingest/seed`) · 단발 CLI · 스크립트 추가
- **무엇을 왜 했는가:** 합성 벤치마크 시드(`load_benchmark_seed.sql`) 외에 [`seed-60-papers.json`](benchmarks/seed/seed-60-papers.json)의 유명 AI 논문 60편을 실제 OpenAlex/DBLP/S2/Europe PMC 파이프라인으로 바로 적재해 로컬 UI에서 테스트할 수 있도록 진입점을 추가함.
- **적용한 OOP 패턴·설계 선택:** 순수 Java `SeedCatalog`(`CL-ING-DOM-003`)를 REST(`CL-ING-AIN-002`)와 단발 CLI(`CL-ING-AIN-003`, `@ConditionalOnProperty`)가 공유하고, 운영 Cloud Run은 `MANUAL_INGESTION_ENABLED="false"`(`403 FORBIDDEN`)로 기본 잠금.
- **변경 파일 및 문서:** `CL-ING-DOM-003`, `CL-ING-AIN-001~003`, `CL-ING-CFG-001`, `CL-SHR-DOM-002`, `CL-SHR-CFG-003`, [`scripts/ingest-seed.sh`](scripts/ingest-seed.sh), [`openapi.yaml`](docs/api/openapi.yaml), [`README.md`](README.md), [개발 일지 03](docs/devlog/2026-12-24-03-manual-seed-ingestion-endpoint-cli.md)
- **검증 결과:** `validate_code_rules.py --strict` · `--check` (**`170/170`**, 드리프트 `0건`), `.env.example` 누락 `0건`, Backend 클린 빌드 **`80/80` 통과** (`37s`, `ArchUnit` `10/10`, 경고 `0건`).

### [2026-12-24 (14차)] `Stage D` (`v2.0`) 완료 — `pgvector` RRF(`EXP-07`) · `k6` 동시성/콜드스타트(`EXP-04`) · Cloud Run · 최종 감사
- **무엇을 왜 했는가:** `CiteLens v2.0` 완성을 위해 Checkpoint 1(`827b651`: `V6` Partial HNSW, `EmbeddingVector`, `ReciprocalRankFusion`, `GeminiEmbeddingAdapter`, `PaperFilterSqlBuilder`, `EXP-07`, UI 토글)과 Checkpoint 2(Docker Compose `api`, Cloud Run `infra/cloudrun/`, `ADR-009`, `k6` 재현 패키지, `EXP-04` 실측, `README.md` 쇼케이스, 최종 Zero-Trust 감사)를 완료해 **전체 7/7 실험(8행 모두) 실측 완료**를 달성함.
- **트러블슈팅 및 핵심 설계 선택:** `AbstractIntegrationTest`의 `random_page_cost=4.0 → 1.1` 정합화로 플래너 힌트 없이 Partial HNSW 자연 선택(`shared hit 4,629 → 534`, `3.304 → 0.331 ms`)을 증명했고, `SearchPapersQueryHandler`에서 `@Transactional`을 제거해 외부 임베딩 I/O 중 DB 커넥션 점유를 차단함. `EXP-04`는 전용 오버라이드로 API 키를 격리한 상태에서 실 컨테이너 `k6` 부하를 수행함.
- **최종 검증 결과 (7대 Zero-Trust 감사 통과):**
  - Backend: **`75/75` 통과** (`34s`, `ArchUnit` `10/10`, 경고 `0건`, 단일 `app.jar` `68,272,277 B`)
  - Frontend: `typecheck` · `lint` · `vitest` **`6 files / 12 tests` (`1.21s`)** · `vite build` (`403.25 kB / gzip 132.18 kB`)
  - `EXP-07`: `Recall@10` / `MRR@10` **`0.000 → 1.000` (`0/8 → 8/8`)**, `429` → `LEXICAL_FALLBACK`
  - `EXP-04` (`Swap: 0B`): 콜드스타트 중앙값 **`5.392 s`**, `60 VU` Spike **`p95 10.15 → 5.20 ms` (-48.8%)**, Hikari 대기 **`41.20 → 17.37 ms` (-57.8%)**, **`507.48 req/s`**, 에러 **`0.00%`**
  - 거버넌스·보안: `166/166` 컴포넌트(`validate_code_rules.py --strict`, `--check`), `.env.example` 누락 `0건`, 평문 시크릿/H2/TS `any` `0건`
- **상세 문서:** [EXP-04/07 리포트](docs/benchmarks/2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md) · [ADR-009](docs/adr/009-pgvector-rrf-hybrid-search-and-cloudrun-sizing.md) · [개발 일지 02](docs/devlog/2026-12-24-02-stage-d-v2-pgvector-k6-cloudrun.md) · [Cloud Run 가이드](infra/cloudrun/README.md)

### [2026-12-24 (13차)] 클라우드 패키징 전 외부 API 11종 전수 조사 · `S2_API_KEY` 신규 연동 · `User-Agent` 표준화 · 가이드 갱신
- **무엇을 왜 했는가:** `Stage D (v2.0)` Cloud Run 패키징 전에 늘어난 모든 외부 학술/LLM/파싱 소스 11종의 키 연결 상태를 전수 조사해 7건의 결함(`API-01`~`API-07`)을 수정함: 미연동이던 `S2_API_KEY`를 `SemanticScholarEnrichmentAdapter`(`CL-ING-AOU-011`)로 실제 연결하고, OpenAlex 빈 쿼리 파라미터 생략, 전 어댑터 공통 `User-Agent` 폴백 통일, `.env.example` 1:1 동기화(`OTEL` 포트 `4318/v1/traces` 수정 포함), `Gemini` 임베딩 설정 선제 반영을 완료함.
- **적용한 OOP 패턴·설계 선택:** `PaperEnrichmentPort` 전략 구현체(`CL-ING-AOU-011`)로 `IngestSeedCorpusHandler` 코어 수정 없이(OCP) Semantic Scholar `/graph/v1/paper/batch`를 연결하고, `x-api-key` 헤더 전송·미설정 시 HTTP `0회` 스킵·Lua `1100ms`·`Bulkhead(1)`·`CircuitBreaker`로 장애를 격리함.
- **변경 파일 및 문서:** `CL-SHR-CFG-003`, `CL-ING-AOU-002/003/009/010/011`, `CL-LNS-AOU-003/004`, `application.yml`, `application-test.yml`, `.env.example`, [API_KEYS_GUIDE.md](docs/API_KEYS_GUIDE.md), [개발 일지 01](docs/devlog/2026-12-24-01-api-keys-audit-and-s2-wiring.md)
- **검증 결과:** 환경변수 1:1 누락 **`0건`**, `validate_code_rules.py --strict` · `--check` (**`157/157`**, 드리프트 `0건`), Backend 클린 빌드 **`70/70` 통과** (`31s`, `ArchUnit` `10/10`, 경고 `0건`, 단일 `app.jar` `68,254,793 B`).
- **다음 작업:** 로컬 `.env` 동기화 확인 후 `Stage D` (`v2.0`: `pgvector` RRF `EXP-07`, `k6` 동시성/콜드스타트 `EXP-04`, Docker Compose `api`·Cloud Run 패키징) 진행

### [2026-12-23 (12차)] `Stage C` (`v1.2`) 완료 — 7/7 Bounded Context 가동 · `FR-402` GROBID/JATS · `FR-502` Outbox/Lease/DLQ · `EXP-05` 실측
- **무엇을 왜 했는가:** 추가 DDL 없이 `V3`/`V4` 스키마 위에 **7번째 Bounded Context(`analysisjob`)**를 개설하고, `FR-402`(OA 라이선스 화이트리스트, `EvidenceVerifier`, GROBID TEI + Europe PMC JATS, XXE 방어, 1회 축 재시도, `OMITTED_UNVERIFIED`), `FR-502`(Short-Lock, DB Unique, `SKIP LOCKED`, Lease 90s, Fencing, `10s→30s→90s` 백오프, DLQ), `BIOMED_HEALTH` Europe PMC Spoke(코어 수정 0줄 OCP 증명), `v1.2` 비동기 폴링 UI를 완성함.
- **최종 검증 결과 (7대 Zero-Trust 감사 통과):**
  - Backend (`Gradle 8.11.1`, 경고 `0건`): **65/65 통과** (`ArchUnit` `10/10`, 단일 `app.jar` `68,247,513 B`, `Swap: 0B`)
  - Frontend (`Node v26.15.1`): `typecheck` · `lint` · `vitest` **6 files / 11 tests (`1.28s`)** · `vite build` (`402.61 kB / gzip 132.04 kB`)
  - `EXP-05` (`WireMock` + `PostgreSQL 16.16` + `Redis 7`): `sync_avg 265.49 ms → async_enqueue_p95 12.62 ms` (**-95.2%, 21.0×**), 20스레드 중복 **`0건`**, 429→`DLQ`, 만료 Lease 회수, GROBID `504`→`ABSTRACT_ONLY`, 환각 노출 **`0건`**, 추정 단가 `$0.8550/1k`
  - 거버넌스·보안: `validate_code_rules.py --strict` · `--check` (`156/156`, 7/7 Bounded Contexts, 위반 `0건`), `openapi.yaml`(`0.6.0-v1.2`) 1:1 일치, H2/시크릿/TS `any` `0건`, XXE 방어 확인
- **상세 문서:** [EXP-05 리포트](docs/benchmarks/2026-12-23-04-exp05-v1-2-async-evidence-fault.md) · [개발 일지 07](docs/devlog/2026-12-23-07-stage-c-v1-2-outbox-evidence-biomed.md)
- **다음 작업:** `Stage D` (`v2.0`: `pgvector` + `Gemini Embedding 2` RRF `EXP-07`, `k6` 동시성·콜드스타트 `EXP-04`, Docker Compose `api` 서비스·Cloud Run 패키징)

### [2026-12-23 (11차)] `Stage B` (`v1.1`) 완료 — CI 핫픽스 · `FR-501` · `FR-301~302` · `FR-201~203` · `v1.1` UI · `EXP-02/03` 실측 · Zero-Trust 감사 통과
- **무엇을 왜 했는가:** GitHub Actions의 `gradle-wrapper.jar` 누락 오류를 수정(`a9b5529`)하고, `v1.1` 전 기능을 수직 슬라이스로 완성함: Redis Lua 토큰 버킷 Rate Limiter + DBLP Spoke(`FR-501`), `WITH RECURSIVE ... CYCLE` + `LATERAL` Top-M + 조상 철회/우려/프리프린트 오염 경고 트리(`FR-301~302`, `79c625d`), 화이트리스트 `FilterPresetAst` + `gemini-3.5-flash-lite` + 규칙 폴백 + `LIMIT 1001` Dry-Run + 3단계 자동 완화(`FR-201~203`), 프론트엔드 `FilterAssistPanel` & `DependencyTreePanel`(React Flow + Dagre).
- **적용한 OOP 패턴·설계 결정:** `1-UseCase-1-Handler`(`PreviewFilterPresetsHandler`, `GetDependencyTreeHandler`), 순수 Java 21 불변 AST·SHA-256 해시·상태 머신(`AutoRelaxationEngine`, `RETRACTED` 제외 불변), Resilience4j `CircuitBreaker` + `SET NX` 스탬피드 락 + Redis soft-fail bypass, `Singleton Container Pattern`으로 통합 테스트 포트 충돌 근본 해결.
- **최종 검증 결과 (7대 Zero-Trust 감사 통과):**
  - Backend (`Gradle 8.11.1`, 경고 `0건`): **55/55 통과** (`ArchUnit` `10/10`, 단일 `app.jar` `68,163,378 B`, `Swap: 0B`)
  - Frontend (`Node v26.15.1`): `typecheck` · `lint` · `vitest` **6 files / 10 tests (`998ms`)** · `vite build` (`400.15 kB / gzip 131.25 kB`)
  - `EXP-02` (10,000편 실 PostgreSQL 16 + Redis 7): 광범위 `5.133→0.801 ms` (`shared hit 523→76`, `CAPPED`), 선택적 `Bitmap Index Scan on idx_papers_peer_reviewed_fts` (`0.567 ms`, `hit=170`), Redis Warm HTTP **`4.310 ms`** (`-86.0%`)
  - `EXP-03` (120-ref 허브 그래프): **`124→1` 쿼리**, `17.56→1.03 ms`, `Execution 0.130 ms` / `shared hit=40`, `payload 10.68 KB`, 오염 감지(`retracted=1, concern=1, preprint=1`)
  - 거버넌스·보안: `validate_code_rules.py --strict` · `--check` (`127/127`, 위반 `0건`), `openapi.yaml`(`0.5.0-v1.1`) 1:1 일치, H2/시크릿/TS `any` `0건`
- **상세 문서:** [EXP-02/03 리포트](docs/benchmarks/2026-12-23-03-exp02-exp03-v1-1-stage-b.md) · [개발 일지 06](docs/devlog/2026-12-23-06-stage-b-v1-1-filterassist-tree-ratelimit.md)
- **다음 작업:** `Stage C` (`v1.2`: `FR-402` GROBID + `EvidenceVerifier`, `FR-502` Outbox/Short-Lock/Lease/DLQ, `BIOMED_HEALTH` Europe PMC 어댑터, `EXP-05`)

### [2026-12-23 (10차)] Stage A 완료 — 분야 프로파일 · 동료심사 판정 엔진 · `V5` Partial Index · 다중 행 Bulk Upsert (`F-10`·`F-12` 해결)
- **무엇을 왜 했는가:** 분야별 DB 선택과 동료심사 검증 요구를 학술 API 6대 함정(`primary_location` 오판, `is_retracted` EoC 과분류, `paratext`/워크숍 혼재, `FWCI` 부재, 어휘 불일치, 트리 단절) 조사로 발전시켜 `SRS v0.4` · `ADR-007~008` · `OpenAPI 0.4.0` · Flyway `V5` · `PeerReviewStatusClassifier` · 로컬 사전(`Retraction Watch`, `DOAJ`, `ICORE`) · `lens` 무결성 가드 · UI를 구현하고, `F-10`(다중 행 `INSERT ... RETURNING`) 및 `F-12`(`PaperLensUnitTest`)를 해소함.
- **최종 검증 결과 (7대 Zero-Trust 감사 통과):**
  - Backend (`Gradle 8.11.1`, 경고 `0건`): **40/40 통과** (`ArchUnit` `10/10`, 단일 `app.jar` `67,823,730 B`, `Swap: 0B`)
  - Frontend (`Node v26.15.1`): `typecheck` · `lint` · `vitest` **4 files / 7 tests (`903ms`)** · `vite build` (`154.94 kB / gzip 50.55 kB`)
  - `EXP-01B` (10,000편 실 PostgreSQL 16): `full_fts 1.80MB → partial_fts 0.84MB (-53.6%)`, `full_btree 0.84MB → partial_btree 0.42MB (-50.0%)`, `shared hit 556 → 253 (-54.5%)`, `Execution 1.685 → 0.536 ms (-68.2%)`
  - `EXP-06` (동등 1,000편+별칭+간선): `721ms → 186ms` (**3.88×**, `5,376.3 rows/s`, `replay_dupes=0`)
  - 거버넌스·보안: `validate_code_rules.py --strict` · `--check` (`84/84`, 위반 `0건`), H2/시크릿/TS `any` `0건`, `RETRACTED`/`PREPRINT` LLM 호출 `0회`
- **상세 문서:** [EXP-01B/06 리포트](docs/benchmarks/2026-12-23-02-exp01b-exp06-stage-a.md) · [개발 일지 05](docs/devlog/2026-12-23-05-stage-a-domain-profiles-peer-review.md)
- **다음 작업:** Stage B (`v1.1`: `FR-201~203`, `FR-301~302` 철회/우려 오염 경고 트리, `FR-501` Redis Rate Limit + DBLP Spoke)

### [2026-12-23 (9차)] IDE(JDT) Null Analysis 비활성화
- **무엇을 왜 했는가 (`NFR-06`):** VS Code Java 확장의 "null 분석 활성화" 알림에 대해, 자체 코드에 null 어노테이션이 0건이고 라이브러리(Spring `@Nullable`·JSpecify) 때문에 뜬 알림이라 활성화 시 경고 노이즈만 커진다고 판단해 비활성화함.
- **설계 선택:** null 안전성은 불변 `record` 생성자 검증 + `sealed` 결과 타입으로 이미 보장. IDE 전용 설정이라 빌드·`ArchUnit`·규칙 검사기에는 영향 없음.
- **변경 파일:** [.vscode/settings.json](.vscode/settings.json) (`java.compile.nullAnalysis.mode: disabled`) · [개발 일지 04](docs/devlog/2026-12-23-04-ide-null-analysis-disabled.md)
- **영향 범위:** 없음 (프로덕션 코드·코드 맵 변경 없음).
- **검증 결과:** 자체 null 어노테이션 import 검색 0건, `validate_code_rules.py --strict`·`index_codebase.py --check` 통과.
- **확인 포인트 / 다음 작업:** Java 확장이 설정을 다시 읽도록 필요 시 `Java: Clean Java Language Server Workspace` 실행. 향후 JSpecify/NullAway 도입 시 ADR 작성 후 `automatic`으로 전환.

### [2026-12-23 (8차)] `v1.0` 핵심 기능 커밋·원격 푸시 및 상시 커밋·푸시 원칙 제정
- **무엇을 왜 했는가:** 사용자 요청에 따라 Zero-Trust 감사를 통과한 `v1.0` 핵심 기능 변경분을 독립 커밋으로 롤백 가능하게 분리하고 원격(`origin/main`)에 푸시했으며, 이후 모든 마일스톤에 적용되도록 [GEMINI.md](GEMINI.md#L7)에 단계별 커밋·푸시 원칙을 영구 반영함.
- **적용한 Git 위생·롤백 전략:** 기능 커밋(`2ffa540`)과 거버넌스 규칙 커밋(`5c8da73`)을 분리해 개별 `revert`가 가능하도록 구성함(`.env`·`backend/bin/`·`docs/chat-raw/` 제외 확인, `.githooks/pre-commit` 통과).
- **검증 결과:**
  - `git push origin main` (`660e1aa..5c8da73 main -> main`, 기존 미푸시 `ee87c93` 포함) 성공
  - `git log -n 4 --oneline --decorate` 확인: `HEAD -> main, origin/main, origin/HEAD` 일치
- **다음 작업:** `v1.1` 구현 계획(`/plan`) 수립 (`FR-201~203`, `FR-301~302`, `FR-501`, `EXP-06` 다중 행 `INSERT`/`COPY` 최적화)

### [2026-12-23 (7차)] `v1.0` 핵심 기능(`FR-102`·`FR-101`·`FR-401`) 구현 · `EXP-01`/`EXP-06` 실측 · Zero-Trust 감사 통과
- **무엇을 왜 했는가:** `v1.0` 스캐폴딩(`ee87c93`) 위에 OpenAlex+arXiv 정규화/배치 적재(`FR-102`), 고급 필터·Keyset 페이징 검색(`FR-101`), 초록 기반 `gemini-helium` 5축 관점 Baseline(`FR-401`)과 최소 UI(`paper`/`lens`)를 수직 슬라이스로 구현하고, 7대 Zero-Trust Stage-Gate Audit 및 실DB 기준선 측정을 완료함.
- **적용한 OOP 패턴·설계 선택:**
  - `domain/` 순수 Java 21 불변 `record`(`Doi`, `ArxivId`, `KeysetCursor`, `PaperLens`, `PromptVersion`), **1 UseCase = 1 Handler**(`IngestSeedCorpusHandler`, `SearchPapersQueryHandler`, `GetPaperLensHandler`, `ExtractAbstractLensHandler`)
  - 외부 LLM I/O 격리(`ExtractAbstractLensHandler`는 `@Transactional` 미적용), `x-goog-api-key` 헤더 전송, `responseJsonSchema` + `thinkingLevel: low` 강제, `ON CONFLICT` 멱등성 보장
- **감사 결함·실측 병목 발견 및 조치:**
  - **`F-09` (해결):** `GeminiLensWireMockIntegrationTest`의 `post` import 충돌 및 `Map.of` 비결정적 키 순서 정규식 실패(`502`) → `WireMock.post` 정규화 + `matchingJsonPath`로 수정해 **34/34 통과**
  - **`F-10` (후속 최적화 기록):** `EXP-06`에서 `batch_upsert_1000`(`393ms`, `2,544.5 rows/s`, 별칭·간선·`tsvector` 포함, **`replay_dupes=0`**)이 `single_insert_1000`(`243ms`, 4컬럼 단독)보다 느린 이유(비동등 기준선 + `insertPaper()` 개별 `RETURNING id` 왕복)를 정직하게 분석·기록함
  - **`F-12` (후속 권장):** `CL-LNS-DOM-004`/`005` 등은 HTTP/WireMock E2E 검증 완료; `v1.1`/`v1.2`에서 순수 단위 테스트 추가 권장
- **최종 검증 결과:**
  - Backend (`Gradle 8.11.1`, `clean bootJar test`, 경고 `0건`): **34/34 통과** (`ArchUnit` `10/10`, 단일 `app.jar` `67,788,009 B`, `Swap: 0B`)
  - Frontend (`Node v26.15.1`): `typecheck` · `lint` · `vitest` **4 files / 6 tests (`633ms`)** · `vite build` (`152.62 kB / gzip 49.81 kB`)
  - `EXP-01` (5,000편 실 PostgreSQL 16): `Execution Time` **`2.202 ms → 0.322 ms` (-85.4%, 6.8×)**, `Planning` `0.487 → 0.123 ms`, `Sort Memory` `91 → 30 kB`, `shared hit` `218 → 226`
  - 보안·계약·거버넌스: `openapi.yaml` DTO 1:1 일치, H2·시크릿·TS `any` `0건`, `validate_code_rules.py --strict` · `--check` · `.githooks/pre-commit` 통과
- **상세 문서:** [EXP-01/06 리포트](docs/benchmarks/2026-12-23-01-exp01-exp06-v1-baseline.md) · [개발 일지 03](docs/devlog/2026-12-23-03-v1-core-features-and-baseline.md)
- **사용자 확인 포인트 / 다음 작업:**
  - [x] `v1.0` 핵심 기능 변경분 커밋 및 원격 푸시 완료 (`2ffa540`, `5c8da73` → `origin/main`)
  - [ ] `v1.1` 착수(`FR-201~203`, `FR-301~302`, `FR-501`, `EXP-06` 다중 행 `INSERT`/`COPY` 최적화)

### [2026-12-23 (6차)] `v1.0` 스캐폴딩 Zero-Trust 감사(`F-01~F-08` 보완) · 상시 규칙 신설 · 클린 재검증
- **무엇을 왜 했는가:** 사용자 요청에 따라 주요 단계 전환마다 **Zero-Trust Stage-Gate Audit**을 상시 강제하는 규칙([zero-trust-stage-audit.md](.agents/rules/zero-trust-stage-audit.md))을 제정하고, `v1.0` 스캐폴딩 커밋 직전에 7대 체크리스트 기반 독립 감사를 수행해 결함 **8건(`F-01~F-08`)**을 선제 제거함.
- **주요 보완:** 단일 `app.jar` 고정 + `backend/.dockerignore`(`F-01`), Gradle `8.11.1` 고정으로 경고 0건(`F-02`), 실DB `EXPLAIN` 2종 + Redis `PING` + `MockMvc` RFC 7807 비밀 비노출 통합 테스트 추가(`F-03`), `ArchUnit` 10개 규칙 확장(`F-04`), `openapi.yaml` `/api/v1/system/meta` 동기화(`F-05`), `.gitignore` `backend/bin/` 추가(`F-06`), `App.test.tsx` 추가(`F-07`), 영구 규칙 제정(`F-08`).
- **최종 검증 결과:**
  - Backend (`Gradle 8.11.1`, `clean bootJar test`): **20/20 통과 (`19s`, deprecation 경고 0건, 단일 `app.jar` 67,680,470 B)** — `ArchUnit` 10/10, `FlywayMigrationIntegrationTest` 3/3, `SystemMetaAndErrorIntegrationTest` 3/3, `PaperIdUnitTest` 4/4
  - Frontend (`Node v26.15.1`): `typecheck` · `lint` · `vitest` **2 files / 4 tests (`583ms`)** · `vite build` (`145.93 kB`, `289ms`)
  - 계약·보안·거버넌스: `openapi.yaml`(`7 paths, 22 schemas`), H2·시크릿 0건, 규칙 5개 `24,205 B`, `validate_code_rules.py --strict` · `--check` · `.githooks/pre-commit` **exit 0 통과**
- **상세 기록:** [2026-12-23-02-v1-scaffolding-and-verification.md](docs/devlog/2026-12-23-02-v1-scaffolding-and-verification.md)

### [2026-12-23 (5차)] `v1.0` 스캐폴딩(B 그룹) 구축 · `Testcontainers`(Docker 29) · `ArchUnit` · `Vitest` 전 항목 통과
- **무엇을 왜 했는가:** `Phase 0` 기준선 커밋(`660e1aa`) 이후 `v1.0` 기능 구현에 즉시 진입할 수 있도록 Backend, Frontend, `benchmarks/`, CI 워크플로우를 구축하고 실DB 마이그레이션까지 검증함.
- **적용한 설계·트러블슈팅:**
  - `shared` 도메인(`PaperId`, `ErrorCode` 정수 HTTP 상태, `DomainException`)·설정(`CiteLensRuntimeProperties` 불변 `record`, `ClockConfig`)·RFC 7807 전역 핸들러·`GET /api/v1/system/meta`를 구축해 프론트엔드 `httpClient.ts`(`CL-SHR-API-001`)와 **크로스스택 자동 링크**를 검증함
  - Docker Engine `29.10.2`(최소 API `1.44+`)와 Spring Boot `3.3.6` 기본 Testcontainers 불일치(400 오류)를 `testcontainers.version = "1.21.4"` 명시로 근본 해결해 실 PostgreSQL 16 + Redis 7 컨테이너에서 Flyway `V1~V4` 및 10개 인덱스 생성을 검증함
  - Frontend `strict: true` + `noUncheckedIndexedAccess` + `@typescript-eslint/no-explicit-any: error` 설정으로 Node `v26.15.1` 호환성 통과 확인
- **주요 추가 파일:** `backend/`(`build.gradle.kts`, `gradlew`, `Dockerfile`, `shared` Java 9개 + 문서 카드 10개, 테스트 4개), `frontend/`(Vite/React 18/TS/ESLint/Vitest, TS/TSX 8개 + 문서 카드 8개, 테스트 1개), [benchmarks/](benchmarks/README.md), [golden-20-papers-rubric.md](docs/benchmarks/golden-20-papers-rubric.md), [ci.yml](.github/workflows/ci.yml)
- **상세 개발 일지:** [2026-12-23-02-v1-scaffolding-and-verification.md](docs/devlog/2026-12-23-02-v1-scaffolding-and-verification.md)
- **검증 결과:**
  - Backend: **12/12 통과** (`ArchitectureFitnessTest` 7/7, `FlywayMigrationIntegrationTest` 1/1 `23.859s`, `PaperIdUnitTest` 4/4)
  - Frontend (`Node v26.15.1`): `typecheck` · `lint` · `vitest` **2/2** · `vite build` **145.93 kB (gzip 47.39 kB)** 통과
  - 거버넌스: `validate_code_rules.py --strict` · `index_codebase.py --check` · `.githooks/pre-commit` **exit 0 통과** (`21개` 프로덕션 파일, 위반 `0건`)
- **사용자 확인 포인트 / 다음 작업:**
  - [ ] `v1.0` 스캐폴딩 변경분 커밋 여부 결정
  - [ ] `v1.0` 핵심 기능 구현 착수 (`FR-102` OpenAlex+arXiv Snowball 적재, `FR-101` 고급 필터/Keyset 검색, `FR-401` 초록 기반 `gemini-helium` 5축 관점 Baseline)

### [2026-12-23 (4차)] Google Gemini 기본 LLM 전환(Google AI Pro 최대 활용) 및 `API_KEYS_GUIDE.md` 작성
- **무엇을 왜 했는가:** 사용자가 구독 중인 **Google AI Pro** 요금제 혜택(월 \$10 Google Cloud/Gemini API 크레딧, 12개월 누적 이월)을 최대한 활용하기 위해 기본 LLM 설정을 Google Gemini로 전환하고, 프로젝트에 필요한 전체 API 키 발급·검증 가이드를 문서화함.
- **주요 변경 파일:** [API_KEYS_GUIDE.md](docs/API_KEYS_GUIDE.md), [.env.example](.env.example), [프로젝트기획.md](docs/프로젝트기획.md), [README.md](README.md)
- **핵심 전략:** Paid Tier 1 할당량(`flash-lite` `4K RPM / 150K RPD`, `helium` `1K RPM / 10K RPD`) 및 2027-01-01 단가 동일화 기준 **`gemini-3.5-flash-lite` (`thinking_level=minimal`) + `gemini-helium` (`thinking_level=low`)** 역할 분리 라우팅, 월 하드캡(`$9.50`), `responseJsonSchema` 네이티브 Structured Outputs, Batch API(50% 할인), Implicit Caching(`$0.075/1M`). (`S2_API_KEY` 승인 전에는 `OpenAlex`+`arXiv`로 `v1.0` 우선 진행)
- **검증 결과:** `index_codebase.py --sync`/`--check`, `validate_code_rules.py --strict`, 마크다운 링크·민감 정보 패턴 점검 완료.

### [2026-12-23 (3차)] `Phase 0` 마감 — A 그룹 실행 환경 · Flyway `V1~V4` · OpenAPI `3.1` · 도메인 기준 데이터 동결
- **무엇을 왜 했는가:** `v1.0` 코드 구현에 들어가기 전에 부족했던 실행 환경(`README.md`, `.env.example`, `docker-compose.yml`), 물리 스키마(Flyway `V1~V4`), API 계약(`openapi.yaml`), 도메인 기준 데이터(`venue-dictionary.json`, 프롬프트 JSON Schema)를 일괄 완성해 첫 실전 양방향 인덱싱(`CL-*-SQL-001` 4건)까지 완료함.
- **적용한 설계·패턴과 이유:**
  - Flyway 마이그레이션을 단일 거대 SQL 대신 4개 Bounded Context(`paper`, `dependencytree`, `lens`, `analysisjob`)로 분할해 코드 문서 카드·영향 범위(`used_by`)를 모듈 단위로 추적 가능하게 구성함
  - `docker-compose.yml`은 `app`/`grobid`/`loadtest`/`observability` 4개 `profiles` 분리 + `cpus`/`mem_limit` 고정으로 메모리 경합·스왑 왜곡을 사전 차단함(`api` 서비스는 `v1.0` Dockerfile 생성 전 주석 템플릿 유지)
  - 모든 Flyway 파일이 `PreToolUse`(`pre_write_guard.py`) 실시간 검사를 1회 통과하고 `index_codebase.py --sync`로 `CL-PPR-SQL-001` 역참조(`CL-TRE/LNS/JOB-SQL-001`)가 자동 주입됨
- **주요 추가 파일:** [README.md](README.md), [.env.example](.env.example), [docker-compose.yml](docker-compose.yml), [prometheus.yml](infra/observability/prometheus.yml), [openapi.yaml](docs/api/openapi.yaml), [V1](backend/src/main/resources/db/migration/V1__init_extensions_and_papers.sql)~[V4](backend/src/main/resources/db/migration/V4__init_analysis_jobs_and_outbox.sql) + 코드 문서 카드/`_FEATURE.md` 8개, [venue-dictionary.json](backend/src/main/resources/data/venue-dictionary.json), [filter-assist-v1.0.json](backend/src/main/resources/prompts/filter-assist-v1.0.json), [lens-v1.0.json](backend/src/main/resources/prompts/lens-v1.0.json)
- **연관 모듈 영향 범위:** 최초 등록 프로덕션 SQL 4개 — `CL-PPR-SQL-001` 수정 시 `CL-TRE-SQL-001`, `CL-LNS-SQL-001`, `CL-JOB-SQL-001` 3개에 전이 영향 발생(`query_index.py --impact` 확인 완료).
- **검증 결과:**
  - `index_codebase.py --sync` 8개 파일 자동 갱신 및 `validate_code_rules.py --strict` / `--check` / `.githooks/pre-commit` **exit 0 통과** (등록 컴포넌트 `4`개, 위반 `0`건)
  - YAML(`docker-compose.yml`, `prometheus.yml`, `openapi.yaml`)·JSON(사전·프롬프트 스키마 3종)·상대 마크다운 링크 무결성 검증 완료
- **사용자 확인 포인트 / 다음 작업:**
  - [ ] `v1.0` 착수 (B 그룹): `backend/`(Gradle Java 21 + Spring Boot 3.3+ + `Testcontainers` + `ArchUnit` + `OpenTelemetry` + Dockerfile), `frontend/`(Vite + React 18 + TS strict + React Flow + Dagre), `benchmarks/{seed,k6,sql}/`, 골든 샘플 20편 검수표, `.github/workflows/ci.yml`
  - *(참고: 현재 호스트에 `docker` 바이너리가 미설치 상태이므로 컨테이너 구동/Testcontainers 테스트 전 Docker Engine 또는 WSL2 Docker 연동 확인 필요)*

### [2026-12-23 (2차)] 정량 성능 검증 거버넌스 · SRS `v0.3` · `ADR-001~006` · `EXP-01~06` 확정
- **무엇을 왜 했는가:** 4대 백엔드 난제(복합 검색, 그래프 탐색, LLM 비용·장애 제어, 재현 가능한 쿼리/적재 튜닝)를 개발 착수 전부터 상시 규칙과 ADR·실험 매트릭스로 고정함(`NFR-06`).
- **적용한 설계·보강 내용:**
  - `engineering-evidence-and-perf.md` 상시 규칙 신설: Docker Compose `profiles`(`app`/`loadtest`/`observability`) + `cpus`/`memory`/`-Xmx` 고정, **H2 금지 + `Testcontainers` 강제**, `OpenTelemetry` Span 계측, 가설→지표→실패/수정 기반 엔지니어링 로그 강제
  - SRS `v0.2` → **`v0.3`** 업그레이드: Filter AST, `statement_timeout`, 정규화 해시 캐시(스탬피드 방어), `pg_trgm` GIN, PostgreSQL `CYCLE` 절, 역방향 커버링 인덱스, `prompt_version`, JDBC Batch/`COPY` 반영
  - 비어 있던 `docs/adr/`에 **초기 ADR 6종(`ADR-001~006`)** 전건 작성 및 `docs/benchmarks/EXPERIMENTS_MATRIX.md` 신설
  - `benchmark-template.md`, `devlog-template.md`, `oop-patterns-catalog.md` 고도화 (`FilterAstNode`, `DryRunCountStrategy`, `KeysetCursor`, `PromptVersion`, `BulkPaperUpsertPort`)
- **주요 변경 파일:** [engineering-evidence-and-perf.md](.agents/rules/engineering-evidence-and-perf.md), [GEMINI.md](GEMINI.md), [프로젝트기획.md](docs/프로젝트기획.md), [docs/adr/](docs/adr/), [EXPERIMENTS_MATRIX.md](docs/benchmarks/EXPERIMENTS_MATRIX.md), [benchmark-template.md](.agents/skills/log-session/resources/benchmark-template.md), [devlog-template.md](.agents/skills/log-session/resources/devlog-template.md), [oop-patterns-catalog.md](.agents/skills/agent-coding-workflow/references/oop-patterns-catalog.md)
- **연관 모듈 영향 범위:** `Phase 0` 문서·거버넌스 보강으로 프로덕션 소스 코드 변경 없음.
- **검증 결과:** 규칙 파일 크기(<24 KB), 마크다운 상대 링크 무결성, `index_codebase.py --sync`/`--check`, `validate_code_rules.py --strict`, `.githooks/pre-commit` 검증 완료.
- **사용자 확인 포인트 / 다음 작업:**
  - [ ] `Phase 0` 잔여 필수 산출물 작성: 루트 `README.md`, `.env.example`, `docker-compose.yml`, Flyway 물리 DDL(`V1__init_schema.sql`), `docs/api/openapi.yaml`, `venue-dictionary`, `prompt_version=v1` 스키마

### [2026-12-23] AI-Agent-First 코딩 거버넌스 · 양방향 코드 인덱싱 · 4중 강제 체계 구축
- **무엇을 왜 했는가:** 코딩을 전부 AI 에이전트가 수행할 계획이므로 인간 편의 대신 **에이전트가 기계적으로 찾고 안전하게 수정할 수 있는 엄격한 OOP·강응집·약결합 규칙**, **코드 문서 간 양방향 인덱싱**, **루트 사용자 확인 대시보드**, 그리고 **규칙 이탈을 물리적으로 차단하는 강제 체계**를 구축함(`NFR-06`).
- **적용한 설계·패턴과 이유:**
  - 7개 Bounded Context 수직 슬라이스 + 헥사고날 아키텍처로 폭발 반경(Blast Radius)을 Feature/Layer 단위로 격리
  - `domain/` 순수 Java 21, **1 UseCase = 1 Handler**, 불변 `record`, `sealed interface`, 합성/Strategy, 생성자 주입 강제 + Java 250줄 / TS 220줄 상한
  - `@citelens-*` 헤더 + 컴포넌트 코드 문서 카드(`docs/code-map/modules/`) + `index_codebase.py` 자동 양방향 `AUTO-INDEX` 링크 주입(공유 REST 엔드포인트 및 DB 테이블 크로스스택 자동 연결 포함)
  - 4중 물리 강제: Always-On 규칙(`GEMINI.md`, `.agents/rules/*.md`) → 워크플로우 스킬(`agent-coding-workflow`) → 라이프사이클 훅(`SessionStart`, `PreToolUse` 실시간 차단, `Stop` 통합 게이트) → Git `pre-commit` 훅(`.githooks/pre-commit`)
- **주요 변경 파일 및 문서 링크:**
  - 규칙: [GEMINI.md](GEMINI.md), [agent-oop-architecture.md](.agents/rules/agent-oop-architecture.md), [code-doc-and-indexing.md](.agents/rules/code-doc-and-indexing.md)
  - 스킬/카탈로그: [agent-coding-workflow SKILL.md](.agents/skills/agent-coding-workflow/SKILL.md), [oop-patterns-catalog.md](.agents/skills/agent-coding-workflow/references/oop-patterns-catalog.md)
  - 자동화 스크립트: `validate_code_rules.py`, `index_codebase.py`, `query_index.py`, `pre_write_guard.py`, `session_start_hook.py`
  - 훅: [hooks.json](.agents/hooks.json), [stop_hook.py](.agents/skills/log-session/scripts/stop_hook.py), [.githooks/pre-commit](.githooks/pre-commit)
  - 코드 맵: [docs/code-map/README.md](docs/code-map/README.md), [INDEX.md](docs/code-map/INDEX.md), [DEPENDENCY_GRAPH.md](docs/code-map/DEPENDENCY_GRAPH.md)
  - 상세 개발 일지: [2026-12-23-01-agent-coding-governance-and-indexing.md](docs/devlog/2026-12-23-01-agent-coding-governance-and-indexing.md)
- **연관 모듈 영향 범위:** `Phase 0` 기반 작업으로 프로덕션 소스 코드 변경 없음; 기존 `log-session`의 `Stop` 훅(`stop_hook.py`)을 코드/문서/대시보드 통합 게이트로 고도화함(`docs/chat-raw/` 자동 백업 기능은 그대로 유지).
- **검증 결과:**
  - 격리 Fixture(Java + TS + SQL + Test) 자동 어설션 스위트 **31/31 통과** (`PreToolUse` 17/17, 양방향 인덱싱·크로스스택·`query_index.py`·드리프트 8/8, `SessionStart`/`Stop` 훅 6/6)
  - 라이브 워크스페이스 `validate_code_rules.py --strict`, `index_codebase.py --check`, `.githooks/pre-commit` **전 항목 exit 0 통과** (`git config core.hooksPath` = `.githooks`)
- **사용자 확인 포인트 / 다음 작업:**
  - [ ] 규칙 임계치(Java 250줄 / TS 220줄, `1-UseCase-1-Handler` 등)가 의도에 맞는지 검토
  - [ ] `Phase 0` 다음 산출물: 초기 `ADR-001`~`ADR-005` 문서화(`docs/adr/`), PostgreSQL 16 Flyway DDL 기준선(`CL-*-SQL-001` + 코드 문서 카드 포함), OpenAPI 명세 동결

### [2026-12-21] 작업·테스트·채팅 통합 자동 기록 체계 구축
- **요약:** `/log-session` 수동 입력 없이도 매 턴 `docs/chat-raw/` 마스킹 원문 자동 백업 및 `docs/devlog/` 자동 누적 갱신(Upsert)을 보장하는 `GEMINI.md` + `Stop` 훅 + `export_session.py` 체계를 구축함 (`stop_hook.py` 5/5 어설션 통과).
- **상세 개발 일지:** [2026-12-21-01-logging-and-skill-setup.md](docs/devlog/2026-12-21-01-logging-and-skill-setup.md)

---

## 7. 핵심 문서 빠른 이동 허브

| 분류 | 경로 | 용도 |
| --- | --- | --- |
| 프로젝트 소개 | [README.md](README.md) | 프로젝트 개요, 성능 검증 요약, 아키텍처, 빠른 시작 |
| 기획 / SRS | [docs/프로젝트기획.md](docs/프로젝트기획.md) | 요구사항(`FR`/`NFR`), 알고리즘, ERD, API 계약, 로드맵 (`v0.6`) |
| API / 실행 환경 | [openapi.yaml](docs/api/openapi.yaml) · [API_KEYS_GUIDE.md](docs/API_KEYS_GUIDE.md) · [docker-compose.yml](docker-compose.yml) · [.env.example](.env.example) | REST 계약(`3.1.0`), API 키·Google AI Pro 가이드, `profiles`/리소스 상한 |
| 상시 규칙 | [GEMINI.md](GEMINI.md) · [OOP](.agents/rules/agent-oop-architecture.md) · [문서·인덱싱](.agents/rules/code-doc-and-indexing.md) · [성능·검증](.agents/rules/engineering-evidence-and-perf.md) · [Zero-Trust 감사](.agents/rules/zero-trust-stage-audit.md) | 에이전트가 매 턴 무조건 따르는 규칙 |
| 코드 지도 | [INDEX.md](docs/code-map/INDEX.md) · [DEPENDENCY_GRAPH.md](docs/code-map/DEPENDENCY_GRAPH.md) · [INDEX.json](docs/code-map/INDEX.json) | 전체 모듈 탐색, 의존성 그래프, `FR/NFR` 추적 |
| 개발 일지 | [docs/devlog/](docs/devlog/) | 세션별 가설·지표·실패/수정 기록 |
| 아키텍처 결정 | [docs/adr/](docs/adr/) | 주요 설계 결정 및 전환 임계점 기록 (`ADR-001~011, 017`) |
| 성능·테스트 원문 | [EXPERIMENTS_MATRIX.md](docs/benchmarks/EXPERIMENTS_MATRIX.md) · [benchmarks/](benchmarks/README.md) · [골든 검수표](docs/benchmarks/golden-20-papers-rubric.md) | `EXP-01~06`, `k6`, `EXPLAIN ANALYZE`, 검수표 |
| CI 파이프라인 | [ci.yml](.github/workflows/ci.yml) | Governance · Backend(`Testcontainers`) · Frontend 자동 검증 |
| 에이전트 스킬 | [agent-coding-workflow](.agents/skills/agent-coding-workflow/SKILL.md) · [log-session](.agents/skills/log-session/SKILL.md) | 표준 코딩·검증·기록 워크플로우 |
