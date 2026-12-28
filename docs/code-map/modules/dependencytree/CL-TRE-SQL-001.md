---
id: CL-TRE-SQL-001
feature: dependencytree
layer: migration
file: backend/src/main/resources/db/migration/V2__init_citation_edges.sql
reqs: [FR-301, FR-302, NFR-02]
pattern: SQL Migration
---

# CL-TRE-SQL-001 — `citation_edges` 및 양방향 커버링 인덱스

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 논문 간 방향성 선행 인용 간선(`citing_paper_id -> cited_paper_id`) 저장 스키마 및 홉별 `LATERAL` Top-M·역방향 `CoCite` 커버링 인덱스 정의.
- **비책임 (Does NOT Own):** 최종 시드 맥락 재가중치 계산, 전순서 DAG 정제, Redis 서브그래프 캐시.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 복합 기본 키: `PRIMARY KEY (citing_paper_id, cited_paper_id)`
- 자기 인용 차단: `CHECK (citing_paper_id <> cited_paper_id)`
- `intent_type`: `METHODOLOGY | RESULT | BACKGROUND | UNKNOWN`
- `base_edge_score`: `[0.0, 1.0]`

## 3. 적용 OOP/데이터 설계 패턴 및 선택 근거
- 정방향 커버링 인덱스 `(citing_paper_id, base_edge_score DESC, cited_paper_id)`로 `WITH RECURSIVE ... CYCLE` + `CROSS JOIN LATERAL`에서 힙 접근을 최소화한다.
- 역방향 커버링 인덱스 `(cited_paper_id, citing_paper_id)`로 공통 인용 밀도(`CoCite`) 계산 시 Index-Only Scan을 유도한다(`EXP-03`, `ADR-001`).

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-SQL-001`(`papers.id`)을 양쪽 컬럼으로 외래 키 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Flyway 마이그레이션 불변 원칙 준수(변경 시 신규 `V5+` 추가).
- 인덱스 컬럼 순서 변경 전 반드시 `EXP-03` 3홉 쿼리 `EXPLAIN (ANALYZE, BUFFERS)`를 재측정한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: Phase 0 물리 DDL 기준선 최초 작성 (`FR-301`, `FR-302`, `NFR-02`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-SQL-001`
- **소스 파일:** [`backend/src/main/resources/db/migration/V2__init_citation_edges.sql`](../../../../backend/src/main/resources/db/migration/V2__init_citation_edges.sql) (`30줄`, `sql`)
- **Bounded Context / Layer:** `dependencytree` / `migration`
- **요구사항:** `FR-301`, `FR-302`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — pg_trgm 확장 및 papers, paper_external_ids 초기 스키마와 검색·필터 인덱스 생성 (`paper/migration`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 비-트랜잭션 halfvec(768) HNSW 컷오버, FORWARD 역방향 Top-M 인덱스, 패싯·허브 Materialized View 생성 (`paper/migration`)
- [`CL-TRE-SQL-002`](CL-TRE-SQL-002.md) — citation_edges 인용 문맥 JSONB(상한 제약)·지지/반박 입장·S2 보강 시각 및 대기 부분 인덱스 추가 (`dependencytree/migration`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`ingestion/adapter-out`)
- [`CL-ING-AOU-014`](../ingestion/CL-ING-AOU-014.md) — 공유 DB 테이블 `citation_edges` (`ingestion/adapter-out`)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 공유 DB 테이블 `citation_edges` (`paper/migration`)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](CL-TRE-AOU-003.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](CL-TRE-AOU-005.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-002`](CL-TRE-SQL-002.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
