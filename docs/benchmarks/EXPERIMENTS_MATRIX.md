# CiteLens 정량 Before → After 실험 매트릭스 (`EXPERIMENTS_MATRIX.md`)

> 이 문서는 CiteLens의 백엔드 난제 해결을 **"동일 데이터셋 · 동일 컨테이너 리소스 상한에서의 재현 가능한 Before → After 인과관계"**로 증명하기 위한 표준 실험 기준선이다.

---

## 1. 표준 실험 매트릭스 (`EXP-01` ~ `EXP-12`, `EXP-01B` 포함)

| ID | 검증 영역 | 비교 시나리오 (Before → After) | 필수 측정 지표 & 도구 | 매핑 요구사항 / ADR | 대상 버전 | 현재 상태 |
| --- | --- | --- | --- | --- | --- | --- |
| **`EXP-01`** | 다중 조건 필터 검색 | `ILIKE '%kw%'` 순차 스캔 + `OFFSET` 페이징 → **`GIN(pg_trgm / tsvector)` + 복합·부분 인덱스 + Keyset(커서) 페이징** | `p50/p95/p99` 지연, `EXPLAIN (ANALYZE, BUFFERS)` (`Shared Hit` vs `Shared Read`), RPS (`k6`) | `FR-101`, `NFR-01`, `ADR-001` | `v1.0`→`v1.1` | `v1.0` Baseline 완료 (`2.202ms → 0.322ms`, [리포트](2026-12-23-01-exp01-exp06-v1-baseline.md)) |
| **`EXP-01B`** | 동료심사 전용 Partial Index | 전체 테이블 인덱스 → **`WHERE review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')` 부분 인덱스** (Soft Classification) | 인덱스 크기(`pg_relation_size` MB/kB), `EXPLAIN (ANALYZE, BUFFERS)`, 검색 `p95` | `FR-101`, `FR-102`, `NFR-01`, `ADR-008` | `Stage A`→`v1.1` | `Stage A` 완료 (FTS `-53.6%`, B-Tree `-50.0%`, `shared hit -54.5%`, [리포트](2026-12-23-02-exp01b-exp06-stage-a.md)) |
| **`EXP-02`** | 필터 프리셋 Dry-Run | 매 요청 정밀 `COUNT(*)`·`GROUP BY` → **Filter AST + 정규화 해시 Redis 캐시(스탬피드 방어) + `statement_timeout` + 제외 프리프린트/철회 수 집계** | Dry-Run `p95` 지연, DB CPU 점유율, 캐시 히트율(%), 제외 건수 정확도 | `FR-202`, `FR-203`, `NFR-01`, `NFR-04`, `ADR-006` | `v1.1` | `v1.1` 실측 완료 (`5.133→0.801ms` / GIN `0.567ms` / Redis `4.310ms`, [리포트](2026-12-23-03-exp02-exp03-v1-1-stage-b.md)) |
| **`EXP-03`** | 인용 의존성 트리 탐색 | 앱 레벨 재귀 BFS/DFS (N+1) → **`WITH RECURSIVE ... CYCLE` + `LATERAL` Top-M + 양방향 커버링 인덱스 + 조상 철회/우려 집계 → Redis 캐시** | 요청당 SQL 쿼리 수(`N+1 → 1`), 깊이별(`1~4`) `p95` 지연, Payload(KB), 오염 집계 비용 | `FR-301`, `FR-302`, `NFR-02`, `ADR-001`, `ADR-008` | `v1.1` | `v1.1` 실측 완료 (`124→1`쿼리, `17.56→1.03ms`, `0.130ms`/`hit=40`, [리포트](2026-12-23-03-exp02-exp03-v1-1-stage-b.md)) |
| **`EXP-04`** | 동시성 · 콜드스타트 | 단일 연결/기본 설정 → **HikariCP 커넥션 풀 · Cloud Run 동시성/최소 인스턴스 튜닝 (`k6` Ramp-up · Spike)** | TPS, 에러율(%), DB 커넥션 대기 시간, 콜드스타트 지연(초) | `NFR-01`, `NFR-02`, `NFR-06`, `ADR-009` | `v2.0` | **`v2.0` 실측 완료** (`p95 10.15→5.20ms`, Hikari 대기 `41.20→17.37ms`, 콜드스타트 중앙값 `5.392s`, [리포트](2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md)) |
| **`EXP-05`** | AI 추천 · 저자 관점 파이프라인 | 동기 LLM 직결 → **정규화 질문 캐시 + JSON Schema + 서킷 브레이커/폴백 + Outbox 배치 분리 (`prompt_version`)** | 캐시 히트율(%), `p95` 응답 시간, 1,000요청당 토큰·추정 비용, 파싱 성공률, 20% 장애 주입 시 가용성(`WireMock`) | `FR-201`, `FR-401`, `FR-402`, `FR-502`, `NFR-03~05`, `ADR-003~005` | `v1.0`→`v1.2` | `v1.2` 실측 완료 (`265.49→12.62ms`, 20스레드 중복 `0건`, DLQ/Lease 검증, [리포트](2026-12-23-04-exp05-v1-2-async-evidence-fault.md)) |
| **`EXP-06`** | 대량 데이터 적재 | 동등 단건 `INSERT` 루프 → **다중 행 `INSERT ... RETURNING` / `COPY` + 로컬 권위 사전 매칭 + 멱등 `ON CONFLICT` Upsert** | 초당 적재 건수(`rows/s`), 전체 배치 소요 시간, 429 에러 건수, **재실행 시 중복 생성 0건** | `FR-102`, `FR-501`, `NFR-03`, `ADR-002`, `ADR-007` | `v1.0`→`Stage A` | `Stage A` 완료 (`721ms → 186ms`, **3.88×**, `replay_dupes=0`, [리포트](2026-12-23-02-exp01b-exp06-stage-a.md)) |
| **`EXP-07`** | 하이브리드 의미 검색 | `tsvector` + `pg_trgm` 단독 → **`pgvector` HNSW (`Gemini Embedding 2`) + `tsvector` RRF 하이브리드 검색** | `Recall@10`, MRR, 어휘 불일치 질의 적중률, `p95` 지연 | `FR-101`, `NFR-01`, `ADR-001`, `ADR-009` | `v2.0` | **`v2.0` 실측 완료** (`Recall/MRR 0.000→1.000`, HNSW `hit 4,629→534`, `3.304→0.331ms`, [리포트](2026-12-24-01-exp04-exp07-v2-hybrid-loadtest.md)) |
| **`EXP-08`** | 대규모 실데이터 스케일업 & `pgvector 1.0` | `10K → 50K → 100K → 250K → 500K` 실데이터 곡선; `vector(768)` vs `halfvec(768)` vs `bit(768)+rerank`; 기본 HNSW vs `iterative_scan=relaxed_order`; 실시간 집계 vs `Materialized View` | 인덱스 크기(MB/GiB), 빌드 시간(`shm_size` 64MB vs 2GB), Recall@10(오버필터링 전후), `p95`, `Shared Hit/Read`, `autovacuum` bloat | `FR-104`, `NFR-08`, `ADR-010`, `ADR-011` | `v2.1` | **`v2.1` 실측 완료** (`halfvec 1,830→915MB`/`2.76×`, MV `199.2→0.131ms`, `fwci>=50` `1→10/10`, `FWD` `hit -96.5%`, [리포트](2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md)) |
| **`EXP-09`** | LLMOps 회귀 통제 · Batch API · 3계층 캐시 | 무검증 프롬프트 변경 → Promptfoo Golden-20 CI(`--repeat 3 --no-cache` Wilson 95% CI); 실시간 vs Gemini Batch API 50%; Exact Hash vs Semantic Cache(`0.90` vs `0.93` vs `0.97` + 하드 제약 격리) | 근거 검증 통과율, `OMITTED` 누락률, 1,000편 백필 단가(USD), 캐시 히트율 vs **오탐률(FPR)** | `FR-402`, `FR-503`, `NFR-03~04`, `ADR-012`, `ADR-013` | `v2.4` | `Stage 5 예정` |
| **`EXP-10`** | 카오스 복원력 & 관측성 MTTR | 정상 경로 테스트 → Toxiproxy 4대 장애 주입(Redis 단절, Redis 1.5s+jitter, PG 2.5s 슬로우, WireMock LLM/GROBID 429/504) | 핵심 API 200 OK 가용성(%), `p95` 상한, HikariCP 고갈 `0건`, Exemplars→Tempo 트레이스 연결률 100% | `FR-504`, `NFR-09`, `NFR-10`, `ADR-014` | `v2.5` | `Stage 6 예정` |
| **`EXP-11`** | 다중 레플리카 & Outbox vs Redis Streams A/B | 단일 인스턴스 Outbox `SKIP LOCKED` → **2레플리카 Nginx + PostgreSQL Outbox vs Redis Streams Consumer Group (`XREADGROUP`/`XAUTOCLAIM`)** + 중도 `api-1` 종료 | 500 동시 잡 처리량(`jobs/s`), 지연 `p95`, DB CPU 점유율, 중복 LLM `0건`, SSE `Last-Event-ID` 유실 `0건` | `FR-503`, `NFR-10`, `ADR-015` | `v2.6` | `Stage 7 예정` |
| **`EXP-12`** | Playwright E2E · `512MB` 경량 사이징 · \$0 배포 준비 | 로컬 Playwright 5대 E2E 자동화 + **`512MB`/`1GB` 초경량 JVM(AppCDS) 로컬 사이징** + **AWS Terraform IaC `validate`/`plan`** + *(선택)* \$0 실배포(AWS Free Plan / 무카드 Koyeb·Azure Students + Neon + Upstash + Cloudflare Pages) | E2E 통과율 100%, `512MB` OOM `0건`·기동시간, *(선택)* \$0 실배포 콜드스타트·비용 | `NFR-03`, `NFR-06`, `ADR-016`, `ADR-017` | `v3.0` | `로컬 E2E·IaC 준비 예정` (실배포는 추후 선택) |

---

## 2. 재현 가능한 벤치마크 패키지 규약 (`benchmarks/` 예정 구조)

개발 착수 시 루트 아래 `benchmarks/` 디렉터리를 아래 규약으로 구성해 누구나 동일한 수치를 재현할 수 있게 한다.

```text
benchmarks/
├── seed/         # 60편 Snowball 시드 목록, 합성/공개 데이터셋 적재 스크립트(규모 명시)
├── k6/           # EXP-01~05 k6 부하 시나리오 스크립트
├── sql/          # EXPLAIN (ANALYZE, BUFFERS) 재현용 SQL 스크립트 (Before/After)
└── profiles/     # 컨테이너 cpus/memory/-Xmx 스펙 메모 및 실행 래퍼
```

### 실측 왜곡 방지 필수 체크리스트
- [ ] Docker Compose `profiles` 분리 실행: **`app`**(`api`, `postgres`, `redis`) 구동 중 **`loadtest`**(`k6`)·**`observability`**(Prometheus/Grafana)와 메모리 경합 금지
- [ ] 컨테이너 `cpus`/`memory`/`shm_size` 상한 및 Spring Boot JVM **`-Xmx` 상한** 명시:
  - **데스크톱 WSL2 기본 (`docker-compose.yml`, 호스트 `15 GiB RAM / 8 vCPU / Swap 0B`):** PostgreSQL `cpus: 2.0`, `mem_limit: 4g`, `shm_size: 2gb`, `shared_buffers=1GB`, `maintenance_work_mem=512MB` (500K `EXP-08` 스케일업용) / API `cpus: 2.0`, `mem_limit: 1g`, `-Xmx640m`
  - **소형/클라우드 재현 오버라이드 (`docker-compose.cloud-sizing.yml`):** PostgreSQL `mem_limit: 1536m`, `shm_size: 512m`, `shared_buffers=384MB`, `maintenance_work_mem=128MB`
  - **호스트 15 GiB 피크 메모리 예산 (`M-12`):** `app + observability` ≈ **`6.5 GiB`**, `ha` 2레플리카 ≈ **`6.4 GiB`**, `512MB` Cloud-Free AppCDS JVM(`-Xms128m -Xmx280m -XX:+UseSerialGC`, `HIKARI_MAX_POOL_SIZE=5`, `HIKARI_MIN_IDLE=0`, OOM Kill `0건`)
- [ ] **`EXP-08` 500K 코퍼스 품질 게이트 (`M-02`):** 계층 다중 샤드 추출로 동료심사 비중 `>= 55%`, 내부 연결 간선 `>= 1,500,000건`, Zipf 허브(`in-degree >= 500`) 실재를 확인한 뒤 측정한다.
- [ ] **`EXP-11` 공정 A/B 규약 (`M-09`):** `nginx` + `api-1` + `api-2`, WireMock LLM `200ms` 지연 고정, 동시 잡 `500건`에서 Outbox vs Redis Streams(`XREADGROUP`/`XAUTOCLAIM`) 비교 + 중도 `docker stop citelens-api-1` 시 SSE `Last-Event-ID` 유실 `0건` 검증.
- [ ] 측정 전후 **`free -h`**로 **Swap 사용량(0 MiB 확인)**을 `docs/benchmarks/` 리포트에 기록
- [ ] 동일 데이터셋·동일 워밍업(Warm-up) 횟수·동일 동시성 조건으로 Before/After 실행
- [ ] 결과 리포트 파일명: `docs/benchmarks/YYYY-MM-DD-NN-expXX-주제.md` ([템플릿](../../.agents/skills/log-session/resources/benchmark-template.md))
