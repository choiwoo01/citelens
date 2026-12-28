---
id: CL-PPR-SQL-001
feature: paper
layer: migration
file: backend/src/main/resources/db/migration/V1__init_extensions_and_papers.sql
reqs: [FR-101, FR-102, NFR-01, NFR-07]
pattern: SQL Migration
---

# CL-PPR-SQL-001 — `papers` · `paper_external_ids` 초기 스키마 및 검색 인덱스

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `pg_trgm` 확장 활성화, 정규화 논문(`papers`) 및 외부 식별자 별칭(`paper_external_ids`) 테이블, 복합 필터·부분 일치·전문 검색(`search_vector`)·카테고리 배열(`GIN`) 인덱스 정의.
- **비책임 (Does NOT Own):** 인용 간선(`CL-TRE-SQL-001`), 저자 관점(`CL-LNS-SQL-001`), 비동기 작업·Outbox(`CL-JOB-SQL-001`).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **핵심 제약:**
  - `papers.venue_tier`: `TOP_CONF | TOP_JOURNAL | OTHER_VENUE | PREPRINT_ONLY`
  - `papers.merged_into_id <> id` (자기 자신 병합 리다이렉트 차단)
  - `paper_external_ids`: `UNIQUE (id_type, external_id)` (`DOI | ARXIV | OPENALEX | S2`)
- **사전 계산 컬럼:** `citation_acceleration NUMERIC(8,3)`, `search_vector TSVECTOR GENERATED ALWAYS AS (...) STORED`

## 3. 적용 OOP/데이터 설계 패턴 및 선택 근거
- `ILIKE '%kw%'` 순차 스캔 대신 `GIN(title gin_trgm_ops)` + `GIN(search_vector)` + 활성 논문 부분 인덱스(`WHERE merged_into_id IS NULL`)를 결합해 `EXP-01`/`EXP-02` 및 `NFR-01`(`p95 200ms`)을 지원한다.
- 정렬 타이브레이커 `id DESC`를 복합 인덱스에 포함해 Keyset(커서) 페이징이 안정적으로 동작한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `citation_edges`, `paper_lenses`, `analysis_jobs`가 모두 `papers(id)` 외래 키를 참조하는 최상위 엔티티 스키마다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Flyway 마이그레이션은 **불변(Immutable)** 원칙을 따른다. 스키마 변경 시 이 파일을 덮어쓰지 말고 새 버전(`V5__...sql`)을 추가한다.
- `papers` 컬럼/인덱스 수정 시 `docs/api/openapi.yaml`과 `EXP-01`/`EXP-02` 실행계획(`EXPLAIN (ANALYZE, BUFFERS)`) 영향 범위를 반드시 확인한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: Phase 0 물리 DDL 기준선 최초 작성 (`FR-101`, `FR-102`, `NFR-01`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-SQL-001`
- **소스 파일:** [`backend/src/main/resources/db/migration/V1__init_extensions_and_papers.sql`](../../../../backend/src/main/resources/db/migration/V1__init_extensions_and_papers.sql) (`79줄`, `sql`)
- **Bounded Context / Layer:** `paper` / `migration`
- **요구사항:** `FR-101`, `FR-102`, `NFR-01`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-SQL-001`](../analysisjob/CL-JOB-SQL-001.md) — analysis_jobs Short-Lock/Lease 상태 및 outbox_events 비동기 발행 테이블 생성 (`analysisjob/migration`)
- [`CL-LNS-SQL-001`](../lens/CL-LNS-SQL-001.md) — paper_lenses 5축 저자 관점 JSONB 및 prompt_version 버전 관리 스키마 생성 (`lens/migration`)
- [`CL-PPR-SQL-002`](CL-PPR-SQL-002.md) — 분야 프로파일·동료심사 다중 신호 상태·FWCI·Topics 컬럼 및 동료심사 전용 부분 인덱스 확장 (`paper/migration`)
- [`CL-TRE-SQL-001`](../dependencytree/CL-TRE-SQL-001.md) — citation_edges 테이블 및 양방향 커버링·LATERAL Top-M 인덱스 생성 (`dependencytree/migration`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — 공유 DB 테이블 `papers` (`filterassist/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-ING-AOU-014`](../ingestion/CL-ING-AOU-014.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — 공유 DB 테이블 `papers` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `paper_external_ids` (`lens/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-002`](CL-PPR-SQL-002.md) — 공유 DB 테이블 `paper_external_ids` (`paper/migration`)
- [`CL-PPR-SQL-002`](CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-002`](../dependencytree/CL-TRE-SQL-002.md) — 공유 DB 테이블 `paper_external_ids` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
