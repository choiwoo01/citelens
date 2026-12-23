# CiteLens 6대 정량 Before → After 실험 매트릭스 (`EXPERIMENTS_MATRIX.md`)

> 이 문서는 CiteLens의 백엔드 난제 해결을 **"동일 데이터셋 · 동일 컨테이너 리소스 상한에서의 재현 가능한 Before → After 인과관계"**로 증명하기 위한 표준 실험 기준선이다.

---

## 1. 6대 표준 실험 매트릭스 (`EXP-01` ~ `EXP-06`)

| ID | 검증 영역 | 비교 시나리오 (Before → After) | 필수 측정 지표 & 도구 | 매핑 요구사항 / ADR | 대상 버전 | 현재 상태 |
| --- | --- | --- | --- | --- | --- | --- |
| **`EXP-01`** | 다중 조건 필터 검색 | `ILIKE '%kw%'` 순차 스캔 + `OFFSET` 페이징 → **`GIN(pg_trgm / tsvector)` + 복합·부분 인덱스 + Keyset(커서) 페이징** | `p50/p95/p99` 지연, `EXPLAIN (ANALYZE, BUFFERS)` (`Shared Hit` vs `Shared Read`), RPS (`k6`) | `FR-101`, `NFR-01`, `ADR-001` | `v1.0`→`v1.1` | 설계 완료 (미측정) |
| **`EXP-02`** | 필터 프리셋 Dry-Run | 매 요청 정밀 `COUNT(*)`·`GROUP BY` → **Filter AST + 정규화 해시 Redis 캐시(스탬피드 방어) + `statement_timeout` + 상한/근사 집계** | Dry-Run `p95` 지연, DB CPU 점유율, 캐시 히트율(%), `EXPLAIN` 비용 | `FR-202`, `FR-203`, `NFR-01`, `NFR-04`, `ADR-006` | `v1.1` | 설계 완료 (미측정) |
| **`EXP-03`** | 인용 의존성 트리 탐색 | 앱 레벨 재귀 BFS/DFS (N+1) → **`WITH RECURSIVE ... CYCLE` + `LATERAL` Top-M + 양방향 커버링 인덱스 → Redis 서브그래프 캐시** | 요청당 SQL 쿼리 수(`N+1 → 1`), 깊이별(`1~4`) `p95` 지연, 응답 Payload 크기(KB), `EXPLAIN` | `FR-301`, `FR-302`, `NFR-02`, `ADR-001` | `v1.1` | 설계 완료 (미측정) |
| **`EXP-04`** | 동시성 · 콜드스타트 | 단일 연결/기본 설정 → **HikariCP 커넥션 풀 · Cloud Run 동시성/최소 인스턴스 튜닝 (`k6` Ramp-up · Spike)** | TPS, 에러율(%), DB 커넥션 대기 시간, 콜드스타트 지연(초) | `NFR-01`, `NFR-02`, `NFR-06` | `v2.0` | 설계 완료 (미측정) |
| **`EXP-05`** | AI 추천 · 저자 관점 파이프라인 | 동기 LLM 직결 → **정규화 질문 캐시 + JSON Schema + 서킷 브레이커/폴백 + Outbox 배치 분리 (`prompt_version`)** | 캐시 히트율(%), `p95` 응답 시간, 1,000요청당 토큰·추정 비용, 파싱 성공률, 20% 장애 주입 시 가용성(`WireMock`) | `FR-201`, `FR-401`, `FR-402`, `FR-502`, `NFR-03~05`, `ADR-003~005` | `v1.0`→`v1.2` | 설계 완료 (미측정) |
| **`EXP-06`** | 대량 데이터 적재 | 단건 `INSERT` 반복(및 단건 API 루프) → **Batch API + JDBC Batch / PostgreSQL `COPY` + 멱등 `ON CONFLICT` Upsert** | 초당 적재 건수(`rows/s`), 전체 배치 소요 시간, 429 에러 건수, **재실행 시 중복 생성 0건** | `FR-102`, `FR-501`, `NFR-03`, `ADR-002` | `v1.0`→`v1.1` | 설계 완료 (미측정) |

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
- [ ] 컨테이너 `cpus`/`memory` 상한 및 Spring Boot JVM **`-Xmx` 상한** 명시 (예: API `cpus: 2`, `memory: 1g`, `-Xmx640m` / PostgreSQL `cpus: 2`, `memory: 1.5g` — 실제 수치는 `docker-compose.yml` 작성 시 고정)
- [ ] 측정 전후 **`free -h`**로 **Swap 사용량(0 MiB 확인)**을 `docs/benchmarks/` 리포트에 기록
- [ ] 동일 데이터셋·동일 워밍업(Warm-up) 횟수·동일 동시성 조건으로 Before/After 실행
- [ ] 결과 리포트 파일명: `docs/benchmarks/YYYY-MM-DD-NN-expXX-주제.md` ([템플릿](../../.agents/skills/log-session/resources/benchmark-template.md))
