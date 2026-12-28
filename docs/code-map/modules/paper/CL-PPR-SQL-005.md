---
id: CL-PPR-SQL-005
feature: paper
layer: migration
file: backend/src/main/resources/db/migration/V8__halfvec_hnsw_and_facet_materialized_views.sql
reqs: [FR-101, FR-301, NFR-01, NFR-02, NFR-08]
pattern: FlywayMigration
---

# CL-PPR-SQL-005 — `V8__halfvec_hnsw_and_facet_materialized_views.sql`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `halfvec(768)` Partial HNSW 표현식 인덱스 무중단 생성 및 구 `vector(768)` HNSW 제거, `FORWARD` 재귀 트리용 역방향 Top-M 인덱스(`idx_citation_edges_reverse_top_m`), 패싯·인용 허브 `Materialized View`(`mv_paper_facet_stats`, `mv_citation_hub_stats`) 및 비-부분 순수 컬럼 `UNIQUE INDEX` 생성.
- **비책임 (Does NOT Own):** `REFRESH MATERIALIZED VIEW CONCURRENTLY` 스케줄링/락 제어 및 `SET LOCAL hnsw.iterative_scan` 쿼리 옵션 적용.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **비-트랜잭션 실행:** 동반 `.sql.conf`(`executeInTransaction=false`) 및 `spring.flyway.postgresql.transactional-lock=false` 조합으로 Flyway 10 `virtualxid` 교착을 차단한다. 본문 내 `BEGIN...COMMIT` 금지.
- **인덱스 정합성:** `idx_papers_peer_reviewed_halfvec_hnsw` 표현식 `(embedding::halfvec(768))`은 `CL-PPR-AOU-003` `ORDER BY`와 1:1 일치해야 한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `halfvec(768)`으로 HNSW 메모리 풋프린트를 약 절반으로 축소하고, `FORWARD` 트리 정렬 병목(`M-02`) 및 대규모 패싯 집계 비용을 DB 인덱스·MV 계층으로 선제 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-AOU-003`이 `halfvec` HNSW 인덱스를, `CL-TRE-AOU-001`이 `idx_citation_edges_reverse_top_m`을, `CL-PPR-AOU-005`가 두 `Materialized View`를 갱신한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Flyway 마이그레이션은 적용 후 변경하지 않는다. `CONCURRENTLY` 실패 시 `pg_index.indisvalid = false` 잔류 여부를 점검해 `DROP INDEX CONCURRENTLY` 후 재생성한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `v2.1 (Stage 2)` 비-트랜잭션 `halfvec(768)` 컷오버, `FORWARD` Top-M 인덱스 및 MV 최초 추가 (`M-01`, `M-02`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-SQL-005`
- **소스 파일:** [`backend/src/main/resources/db/migration/V8__halfvec_hnsw_and_facet_materialized_views.sql`](../../../../backend/src/main/resources/db/migration/V8__halfvec_hnsw_and_facet_materialized_views.sql) (`55줄`, `sql`)
- **Bounded Context / Layer:** `paper` / `migration`
- **요구사항:** `FR-101`, `FR-301`, `NFR-01`, `NFR-02`, `NFR-08`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-SQL-004`](CL-PPR-SQL-004.md) — pgvector 버전 안전 갱신 가드, 저자(authors)·paper_authors·OpenAlex 병합 리다이렉트·증분 워터마크 테이블 추가 (`paper/migration`, `declared`)
- [`CL-TRE-SQL-001`](../dependencytree/CL-TRE-SQL-001.md) — citation_edges 테이블 및 양방향 커버링·LATERAL Top-M 인덱스 생성 (`dependencytree/migration`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — 공유 DB 테이블 `papers` (`filterassist/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`ingestion/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-ING-AOU-014`](../ingestion/CL-ING-AOU-014.md) — 공유 DB 테이블 `citation_edges` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — 공유 DB 테이블 `papers` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-005`](CL-PPR-AOU-005.md) — 공유 DB 테이블 `mv_citation_hub_stats` (`paper/adapter-out`)
- [`CL-PPR-AOU-005`](CL-PPR-AOU-005.md) — 공유 DB 테이블 `mv_paper_facet_stats` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-002`](CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-001`](../dependencytree/CL-TRE-SQL-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)
- [`CL-TRE-SQL-002`](../dependencytree/CL-TRE-SQL-002.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
