---
id: CL-ING-AOU-001
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/JdbcBulkPaperUpsertAdapter.java
reqs: [FR-102, NFR-03]
pattern: JdbcBatchAdapter
---

# CL-ING-AOU-001 — `JdbcBulkPaperUpsertAdapter`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** JDBC Batch 및 ON CONFLICT 기반 논문·별칭·인용 간선 멱등 대량 Upsert 어댑터.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/JdbcBulkPaperUpsertAdapter.java`
- **패턴 / 계층:** `JdbcBatchAdapter` (`ingestion` / `adapter-out`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `JdbcBatchAdapter` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-ING-AOU-001`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-102, NFR-03`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/JdbcBulkPaperUpsertAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/JdbcBulkPaperUpsertAdapter.java) (`237줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-102`, `FR-103`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-AOU-005`](CL-ING-AOU-005.md) — 다중 행 INSERT ... RETURNING SQL 생성 및 V5 신뢰성 컬럼 PreparedStatement 바인더 (`ingestion/adapter-out`, `declared`)
- [`CL-ING-AOU-016`](CL-ING-AOU-016.md) — authors·paper_authors 정렬 배치 Upsert(데드락 방지·ORCID 병합·구 링크 정리) 헬퍼 (`ingestion/adapter-out`, `declared`)
- [`CL-ING-POU-002`](CL-ING-POU-002.md) — JDBC Batch 멱등 Upsert 영속화 포트 (`ingestion/port-out`, `code_import`)
- [`CL-PPR-DOM-003`](../paper/CL-PPR-DOM-003.md) — 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — 공유 DB 테이블 `papers` (`filterassist/adapter-out`)
- [`CL-ING-AOU-014`](CL-ING-AOU-014.md) — 공유 DB 테이블 `citation_edges` (`ingestion/adapter-out`)
- [`CL-ING-AOU-014`](CL-ING-AOU-014.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](CL-ING-AOU-019.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](CL-ING-AOU-019.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — 공유 DB 테이블 `papers` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `paper_external_ids` (`lens/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](../paper/CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](../paper/CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](../paper/CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — 공유 DB 테이블 `paper_external_ids` (`paper/migration`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-002`](../paper/CL-PPR-SQL-002.md) — 공유 DB 테이블 `paper_external_ids` (`paper/migration`)
- [`CL-PPR-SQL-002`](../paper/CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](../paper/CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](../paper/CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 공유 DB 테이블 `citation_edges` (`paper/migration`)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-001`](../dependencytree/CL-TRE-SQL-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)
- [`CL-TRE-SQL-002`](../dependencytree/CL-TRE-SQL-002.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)
- [`CL-TRE-SQL-002`](../dependencytree/CL-TRE-SQL-002.md) — 공유 DB 테이블 `paper_external_ids` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
