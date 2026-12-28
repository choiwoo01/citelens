---
id: CL-PPR-AOU-003
feature: paper
layer: adapter-out
file: backend/src/main/java/com/citelens/paper/adapter/out/persistence/JdbcPaperVectorSearchAdapter.java
reqs: [FR-101, NFR-01]
pattern: JdbcQueryAdapter
---

# CL-PPR-AOU-003 — `JdbcPaperVectorSearchAdapter`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `pgvector` **`halfvec(768)`** 코사인 거리 연산자(`<=>`) 기반 Top-K 근사 최근접 검색(`SET LOCAL hnsw.iterative_scan = relaxed_order` + `max_scan_tuples = 20000`) 및 `papers.embedding` 저장.
- **비책임 (Does NOT Own):** 텍스트 임베딩 생성, 어휘 검색, RRF 융합.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `searchByVector()`는 반드시 **`@Transactional(readOnly = true)`** 안에서 실행해 `SET LOCAL` 옵션이 JDBC `autocommit=true`로 무시되지 않도록 보장한다(`M-01`).
- `(embedding::halfvec(768)) <=> CAST(:queryEmbedding AS halfvec(768))` 표현식과 `review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')` 조건으로 `idx_papers_peer_reviewed_halfvec_hnsw` 인덱스를 활용한다.
- 리터럴은 `EmbeddingVector.toPgVectorLiteral()` 바인드 변수로만 전달한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `CL-PPR-AOU-004`(`PaperFilterSqlBuilder`)를 합성해 공통 메타데이터 필터 중복을 제거한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-APP-001`(`SearchPapersQueryHandler`)이 하이브리드 검색 시 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `WHERE` 절에 `search_vector @@ ...`를 추가하면 어휘 불일치 논문이 탈락하므로 절대 결합하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `Stage D (v2.0)` `pgvector` Partial HNSW 어댑터 최초 작성 (`FR-101`, `EXP-07`)
- `2026-12-24`: `v2.1 (Stage 2)` `halfvec(768)` 표현식 전환 및 `@Transactional(readOnly = true)` + `SET LOCAL hnsw.iterative_scan = relaxed_order` 적용 (`M-01`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-AOU-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/adapter/out/persistence/JdbcPaperVectorSearchAdapter.java`](../../../../backend/src/main/java/com/citelens/paper/adapter/out/persistence/JdbcPaperVectorSearchAdapter.java) (`130줄`, `java`)
- **Bounded Context / Layer:** `paper` / `adapter-out`
- **요구사항:** `FR-101`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 어휘·벡터 검색 어댑터 공용 SQL SELECT/WHERE 조건 빌더 및 ResultSet 매퍼 (`paper/adapter-out`, `declared`)
- [`CL-PPR-DOM-009`](CL-PPR-DOM-009.md) — 논문 고급 필터·분야 프로파일·동료심사 신뢰 조건 불변 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-010`](CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-019`](CL-PPR-DOM-019.md) — 768차원 L2 정규화 임베딩 벡터 불변 값 객체 및 pgvector 리터럴 변환기 (`paper/domain`, `code_import`)
- [`CL-PPR-POU-003`](CL-PPR-POU-003.md) — pgvector 코사인 유사도 Top-K 조회 및 임베딩 저장 아웃바운드 포트 (`paper/port-out`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — 공유 DB 테이블 `papers` (`filterassist/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — 공유 DB 테이블 `papers` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-002`](CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
