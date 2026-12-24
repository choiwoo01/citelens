# ADR-001: 단일 PostgreSQL 16 통합 저장소 우선 채택

- **상태:** Accepted
- **작성일:** 2026-12-23
- **적용 버전:** Phase 0 ~ v1.2 (병목 실측 전까지 유지)
- **관련 요구사항:** `FR-101`, `FR-202`, `FR-301`, `FR-302`, `FR-401`, `FR-502`, `NFR-01`, `NFR-02`, `NFR-06`

---

## 1. 배경 및 문제 상황 (Context)
- CiteLens는 논문 메타데이터 복합 필터 검색, 5축 저자 관점 JSONB 저장, 1~3홉 선행 인용 그래프 탐색, Transactional Outbox 비동기 작업을 모두 처리해야 한다.
- 1인 개발 환경(WSL2 메모리 제약·운영 후보 Cloud Run 서버리스 과금 구조)에서 초기부터 PostgreSQL + Elasticsearch + Neo4j + Kafka를 동시 구동하면 **메모리 OOM·스왑 왜곡, 분산 트랜잭션 정합성 비용, 운영 복잡도**만 급증하고 정량적 근거 없는 오버엔지니어링이 된다.

## 2. 검토한 대안 (Considered Options)
1. **대안 A (채택): 단일 PostgreSQL 16 통합 엔진 (`v1.0`~`v1.2`)**
   - `GIN(tsvector)` + `GIN(pg_trgm)` + 복합/부분 인덱스로 검색·Dry-Run 처리, `JSONB`로 5축 관점 저장, `WITH RECURSIVE ... CYCLE` + `CROSS JOIN LATERAL` + 양방향 커버링 인덱스로 1~3홉 인용 탐색, `outbox_events`로 비동기 정합성 보장.
2. **대안 B (기각/보류): 초기부터 Elasticsearch + Neo4j 폴리글랏 저장소 도입**
   - 검색·그래프 전용 성능 잠재력은 높으나, 이중 쓰기(CDC/Outbox 동기화) 정합성 결함 위험과 로컬·클라우드 고정 RAM 비용이 현재 데이터 규모(2,000~50,000편) 대비 과도함.
3. **대안 C (기각): SQLite / H2 임베디드 DB 기반 프로토타입**
   - `pg_trgm`, `tsvector`, `CYCLE`, `LATERAL`, `FOR UPDATE SKIP LOCKED`, `ON CONFLICT` 등 핵심 검증 기능이 동작하지 않아 실전 실행계획 검증(`EXPLAIN ANALYZE`)이 불가능함.

## 3. 결정 사항 및 근거 (Decision)
- **`v1.0`~`v1.2` 주 저장소는 PostgreSQL 16 단일 RDBMS로 통합**하고, 인메모리 보조 계층으로만 Redis 7(`v1.1`~)을 둔다.
- 통합 테스트 역시 H2를 금지하고 `Testcontainers`(PostgreSQL 16 + Redis 7)로 동일 엔진에서 실행계획과 동시성 제약을 검증한다.
- 모든 복잡 조회 최적화는 동일 데이터셋·동일 컨테이너 상한에서 `EXP-01`~`EXP-03` Before → After 실측으로 증명한다.

## 4. 결과 및 트레이드오프 (Consequences & Trade-offs)
- **기대 효과 (Pros):**
  - ACID 단일 트랜잭션으로 메타데이터·인용 간선·Outbox·분석 작업 상태의 정합성을 단순하게 보장
  - 컨테이너 메모리 절감 및 Cloud SQL 단일 인스턴스 기반 저비용 운영
  - 인덱스·실행계획(`EXPLAIN (ANALYZE, BUFFERS)`)·`CYCLE`/`LATERAL` 튜닝 역량을 면접 근거로 선명하게 증명
- **감수하는 한계/비용 (Cons & Risks):**
  - 무제한 깊이 양방향 그래프 탐색이나 다국어 형태소·BM25 고급 랭킹에는 전용 엔진(Neo4j/Elasticsearch) 대비 한계가 존재
  - `citation_edges` 및 `papers`가 수백만 행 이상으로 커지면 단일 DB CPU/메모리 경합이 가시화될 수 있음

## 5. 향후 전환 트리거 (Evolution Threshold)
- **그래프 DB(`Neo4j`) 분리 검토:** 시드 논문 **5만 편 이상**에서 양방향 커버링 인덱스 + `CYCLE`/`LATERAL` + Redis 서브그래프 캐시 적용 후에도 3홉 트리 캐시 미스 **`p95 > 500ms`**가 지속될 때 (`EXP-03`).
- **검색 엔진(`OpenSearch`/`Elasticsearch`) 분리 검토:** `GIN(tsvector/pg_trgm)` + 복합/부분 인덱스 + Keyset 페이징 튜닝 후에도 복합 필터/Dry-Run **`p95 > 200ms`**가 지속되거나 다국어 형태소·퍼지 가중치 랭킹 요구가 추가될 때 (`EXP-01`, `EXP-02`).

## 6. 500K `EXP-08` 실측 보정 (`2026-12-24`)
- `500,000`편 실데이터(`1,665,759` 내부 간선, 최대 허브 `in-degree=3,150`) 실측 결과 FTS **`14.883 ms`**, B-Tree **`58.843 ms`**, `FORWARD` 3홉 **`19.925 ms`**(`hit=332`), `BACKWARD` 3홉 **`11.173 ms`**, 패싯 MV **`0.131 ms`**로 단일 PostgreSQL 16 유지 근거가 재확인됨([`EXP-08` 리포트](../benchmarks/2026-12-24-04-exp08-500k-scaleup-halfvec-mv.md), [`ADR-010`](010-pgvector-halfvec-iterative-scan-and-mv-thresholds.md)).
- 전환 임계점을 **Neo4j: 1,000만 간선+ / 4홉+ `p95 > 500ms`**, **OpenSearch: 200만 편+ / 다국어 BM25 `p95 > 200ms`**로 상향 보정함.
