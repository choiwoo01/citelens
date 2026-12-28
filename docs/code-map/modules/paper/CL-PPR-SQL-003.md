---
id: CL-PPR-SQL-003
feature: paper
layer: migration
file: backend/src/main/resources/db/migration/V6__add_pgvector_embeddings.sql
reqs: [FR-101, NFR-01]
pattern: FlywayMigration
---

# CL-PPR-SQL-003 — `V6__add_pgvector_embeddings.sql`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** PostgreSQL 16 `pgvector` 확장 활성화, `papers.embedding vector(768)` / `embedding_model` 컬럼 추가, 동료심사 통과 논문 전용 Partial HNSW 코사인 인덱스 생성.
- **비책임 (Does NOT Own):** 임베딩 생성 HTTP 호출 및 RRF 순위 융합 로직.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **인덱스:** `idx_papers_peer_reviewed_embedding_hnsw` (`USING hnsw (embedding vector_cosine_ops)`, `m = 16`, `ef_construction = 64`).
- **부분 조건:** `merged_into_id IS NULL AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED') AND embedding IS NOT NULL`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `ADR-008` Soft Classification 전략을 벡터 인덱스에도 일관 적용해 프리프린트·철회 논문이 HNSW 메모리와 탐색 그래프를 오염시키지 않도록 격리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-AOU-003`(`JdbcPaperVectorSearchAdapter`)이 `embedding <=> CAST(:queryEmbedding AS vector)` 연산자로 이 인덱스를 활용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Flyway 마이그레이션은 적용 후 내용을 변경하지 않는다. 차원 수 변경 시 신규 버전(`V7__...`)을 추가한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `Stage D (v2.0)` `pgvector` + Partial HNSW 인덱스 최초 추가 (`FR-101`, `EXP-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-SQL-003`
- **소스 파일:** [`backend/src/main/resources/db/migration/V6__add_pgvector_embeddings.sql`](../../../../backend/src/main/resources/db/migration/V6__add_pgvector_embeddings.sql) (`21줄`, `sql`)
- **Bounded Context / Layer:** `paper` / `migration`
- **요구사항:** `FR-101`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-SQL-002`](CL-PPR-SQL-002.md) — 분야 프로파일·동료심사 다중 신호 상태·FWCI·Topics 컬럼 및 동료심사 전용 부분 인덱스 확장 (`paper/migration`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-SQL-004`](CL-PPR-SQL-004.md) — pgvector 버전 안전 갱신 가드, 저자(authors)·paper_authors·OpenAlex 병합 리다이렉트·증분 워터마크 테이블 추가 (`paper/migration`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — 공유 DB 테이블 `papers` (`filterassist/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — 공유 DB 테이블 `papers` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-002`](CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
