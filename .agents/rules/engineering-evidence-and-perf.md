---
trigger: always_on
description: CiteLens 핵심 백엔드 난제 가드레일, 실측 신뢰도(Docker profiles/-Xmx/Testcontainers/OpenTelemetry), EXP-01~12 Before→After 검증 및 자연스러운 엔지니어링 문서 톤·단계 표기 규칙
---

# CiteLens Engineering Evidence & Performance Verification Rules

이 규칙은 CiteLens의 **대규모 복합 검색 · 그래프 탐색 최적화 · LLM 비용/장애 제어 · 재현 가능한 쿼리/적재 튜닝**을 신뢰할 수 있는 정량 실험으로 검증하기 위해 개발 전 단계에서 상시 강제한다.

## 1. 핵심 백엔드 엔지니어링 과제

CiteLens는 아래 **4대 백엔드 난제**의 정량 해결을 최우선 목표로 삼는다.
1. **대규모 복합 검색 & Dry-Run 미리보기** (`FR-101`, `FR-202`, `EXP-01`, `EXP-02`, `EXP-07`, `EXP-08`)
2. **인용 그래프(트리) 탐색 최적화 & 순환·허브 폭발 방어** (`FR-301`, `FR-302`, `EXP-03`)
3. **신뢰할 수 없는 외부 LLM의 비용·장애 격리 & 배치 분리** (`FR-201`, `FR-401`, `FR-402`, `FR-502`, `EXP-05`, `EXP-09`)
4. **재현 가능한 데이터 적재·커넥션 풀·복원력·수평 확장 튜닝** (`FR-102`, `FR-104`, `FR-501`, `EXP-04`, `EXP-06`, `EXP-10`, `EXP-11`)

## 2. 실측 신뢰도 및 실행 환경 고정 가드레일

1. **컨테이너 리소스 상한 & JVM `-Xmx` 명시:**
   - Docker Compose에는 모든 주요 컨테이너의 `cpus`·`memory` 상한과 Spring Boot JVM `-Xmx` 상한을 명시한다(로컬/클라우드 동등 조건 재현).
   - `docker-compose.yml`은 반드시 **`profiles` (`app` / `loadtest` / `observability`)**를 분리해 부하 생성기(`k6`)와 모니터링 도구가 앱·DB 메모리를 잠식해 스왑 왜곡을 만들지 않도록 한다.
   - 모든 벤치마크 실행 전후 `free -h` 기준 Swap 사용량(필요 시 `/proc/vmstat` 델타 포함)과 컨테이너 스펙을 `docs/benchmarks/`에 기록한다.
2. **실DB 통합 테스트 (`Testcontainers` 강제, H2 금지):**
   - 통합 테스트에서 **H2 인메모리 DB 사용을 금지**한다(`pg_trgm`, `tsvector`, `WITH RECURSIVE ... CYCLE`, `CROSS JOIN LATERAL`, `ON CONFLICT`, `FOR UPDATE SKIP LOCKED` 동작 불일치 방지).
   - 반드시 `Testcontainers`로 실제 `PostgreSQL 16` + `Redis 7` 컨테이너를 구동한다.
3. **구간별 관측성 (`OpenTelemetry`):**
   - Micrometer/Actuator 메트릭과 함께 **`OpenTelemetry` 분산 추적 Span**을 `API → DB/Redis → 외부 학술/LLM API` 경계에 연결해 병목 구간을 수치로 분리한다.

## 3. 3대 핵심 백엔드 난제 구현 가드레일

- **검색 & 필터 프리셋 Dry-Run:**
  - `ILIKE '%kw%'` 순차 스캔·깊은 `OFFSET` 대신 **`GIN (pg_trgm)` / `GIN (tsvector)` + 복합/부분 인덱스 + Keyset(커서) 페이징**을 사용한다.
  - 사용자·LLM 필터 조건은 화이트리스트 기반 **Filter AST**로 파싱·검증해 SQL 인젝션과 과도한 `OR`/`IN` 조건 폭발(최대 깊이·분기 수 상한)을 원천 차단한다.
  - Dry-Run 조회는 전용 **`SET LOCAL statement_timeout`**, 정규화 조건 SHA-256 해시 **Redis 캐시(스탬피드 방어)**, 대량 결과 시 정밀 `COUNT(*)` 전체 스캔 대신 **상한 집계(`LIMIT 1001`) 또는 PostgreSQL 통계 근사치** 전환과 연도별 분포 반환을 적용한다.
- **인용 의존성 트리 탐색:**
  - 앱 레벨 재귀 BFS/DFS(N+1 DB 조회)를 금지한다.
  - **PostgreSQL 14+ 네이티브 `WITH RECURSIVE ... CYCLE` 절**(1차 DB 차단) + `CROSS JOIN LATERAL` 홉별 Top-M 절삭 + **양방향 커버링 인덱스** `(citing_paper_id, base_edge_score DESC, cited_paper_id)` 및 `(cited_paper_id, base_edge_score DESC, citing_paper_id)` + 도메인 전순서 DAG 정제 + Redis 서브그래프 캐시 + 응답 Payload(KB) 상한을 결합한다.
- **AI 필터 추천 · 저자 관점 · 대량 적재:**
  - LLM 읽기(조회) 경로와 쓰기(사전 추출) 경로를 분리하고, 모든 관점/작업 레코드에 **`schema_version` + `prompt_version` + `model_name`**을 기록한다.
  - 실시간 자연어 필터 추천은 정규화/유사 질문 Redis 캐시 + JSON Schema 엄격 검증 + 서킷 브레이커 + 규칙 기반 폴백을 강제한다.
  - DB 대량 적재는 단건 `INSERT` 루프를 금지하고 **JDBC Batch / PostgreSQL `COPY` + 멱등 `ON CONFLICT` Upsert**(재실행 시 중복 0건)를 사용한다.

## 4. 표준 Before → After 실험 (`EXP-01`~`EXP-12`) & 가설 중심 로그

- 성능·인덱스·캐시·동시성·배치 변경 작업은 [`docs/benchmarks/EXPERIMENTS_MATRIX.md`](../../docs/benchmarks/EXPERIMENTS_MATRIX.md)의 해당 실험(`EXP-01`~`EXP-12`)을 **동일 데이터셋·동일 컨테이너 스펙**에서 Before → After 실측한다.
- SQL 최적화는 반드시 **`EXPLAIN (ANALYZE, BUFFERS)` 핵심 줄(`Shared Hit` vs `Shared Read`, `Execution Time`)**을 `docs/benchmarks/`에 발췌 보관한다.
- `docs/devlog/`에는 채팅 원문 복사가 아닌 **가설 → 관측 지표 → 실패/기각 원인 → 수정 결과** 인과 구조로 기록해 설계 근거와 트레이드오프를 명확히 추적한다.

## 5. 문서 톤 및 단계 표기 규약

- 로드맵·버전·작업 범위는 시간 의존적 라벨(예: 주 단위·달 단위 일정 표기) 대신 **마일스톤 단계(`Phase 0`, `Stage A`~`D`, `Stage 1`~`8`)**와 버전 태그(`v1.0`~`v3.0`)로 표기한다.
- README, 기획서, ADR, 벤치마크 리포트, 개발 일지 등 모든 문서는 특정 평가·지원 목적을 노골적으로 드러내거나 타 프로젝트를 비교 대상으로 언급하는 문구를 배제하고, **실제 엔지니어링 프로젝트의 자연스러운 기술 서술 어조**를 유지한다.
