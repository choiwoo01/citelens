---
id: CL-TRE-SQL-002
feature: dependencytree
layer: migration
file: backend/src/main/resources/db/migration/V9__enrich_citation_contexts_stance_and_cocitation.sql
reqs: [FR-303, FR-304, NFR-07]
pattern: FlywayMigration
---

# CL-TRE-SQL-002 — V9__enrich_citation_contexts_stance_and_cocitation

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `citation_edges` 테이블에 `citation_contexts JSONB`, `citation_stance`, `s2_enriched_at` 컬럼 및 `M-03` 길이 상한 체크 제약, 미보강 대기 부분 인덱스를 추가한다.
- **비책임 (Does NOT Own):** S2 API 호출 및 입장 분류 로직.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 컬럼/제약:** `CASE WHEN jsonb_typeof(citation_contexts) = 'array' THEN jsonb_array_length(citation_contexts) <= 2 AND length(citation_contexts::text) <= 1200 AND octet_length(citation_contexts::text) <= 4096 ELSE false END`, `citation_stance IN ('SUPPORTING','CONTRASTING','MENTIONING','UNCLASSIFIED')`.
- **부분 인덱스:** `idx_citation_edges_s2_pending (citing_paper_id) WHERE s2_enriched_at IS NULL`, `idx_paper_external_ids_doi_lower (lower(external_id)) WHERE id_type = 'DOI'`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- DB 레벨 체크 제약으로 저장 비대화(`M-03`, `NFR-07`)를 이중 방어한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `JdbcCitationEdgeContextAdapter`, `JdbcCitationSubgraphAdapter`, `JdbcRetractionImpactAdapter`가 공유한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 이미 적용된 Flyway 스크립트 내용을 수정하지 말고 신규 버전으로 진화시킨다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`Stage 3 / v2.2`, `FR-303`, `FR-304`, `NFR-07`)
- `2026-12-28`: CP1 감사 수정 (`F-04`, `F-15`) — `CASE` 타입 가드·UTF-8 `octet_length <= 4096`·소문자 DOI 부분 인덱스 추가

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-SQL-002`
- **소스 파일:** [`backend/src/main/resources/db/migration/V9__enrich_citation_contexts_stance_and_cocitation.sql`](../../../../backend/src/main/resources/db/migration/V9__enrich_citation_contexts_stance_and_cocitation.sql) (`35줄`, `sql`)
- **Bounded Context / Layer:** `dependencytree` / `migration`
- **요구사항:** `FR-303`, `FR-304`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-SQL-001`](CL-TRE-SQL-001.md) — citation_edges 테이블 및 양방향 커버링·LATERAL Top-M 인덱스 생성 (`dependencytree/migration`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`ingestion/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-014`](../ingestion/CL-ING-AOU-014.md) — 공유 DB 테이블 `citation_edges` (`ingestion/adapter-out`)
- [`CL-ING-AOU-014`](../ingestion/CL-ING-AOU-014.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `paper_external_ids` (`lens/adapter-out`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — 공유 DB 테이블 `paper_external_ids` (`paper/migration`)
- [`CL-PPR-SQL-002`](../paper/CL-PPR-SQL-002.md) — 공유 DB 테이블 `paper_external_ids` (`paper/migration`)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 공유 DB 테이블 `citation_edges` (`paper/migration`)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](CL-TRE-AOU-003.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](CL-TRE-AOU-005.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-001`](CL-TRE-SQL-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
