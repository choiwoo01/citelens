---
id: CL-TRE-AOU-005
feature: dependencytree
layer: adapter-out
file: backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcRetractionImpactAdapter.java
reqs: [FR-304, NFR-02]
pattern: JdbcRecursiveCteAdapter
---

# CL-TRE-AOU-005 — JdbcRetractionImpactAdapter

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `idx_citation_edges_reverse_top_m` 기반 `FORWARD` 1~3홉 `WITH RECURSIVE ... CYCLE`(홉당 `LIMIT 30`, 총 `<=100편`)로 철회·우려 논문의 하위 영향 반경과 `METHODOLOGY`/`RESULT` 위험 건수를 집계한다.
- **비책임 (Does NOT Own):** HTTP 직렬화 및 캐싱.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `TransactionTemplate(readOnly=true, REQUIRES_NEW)` + `SET LOCAL statement_timeout = 1000`으로 실행하며 `57014` 타임아웃 시 `truncated=true` 빈 리포트로 안전 강등한다. `LIMIT 101` 조회로 `truncated` 여부를 정확히 계산하고, 중복 하위 논문은 최소 홉·`METHODOLOGY`/`RESULT`·`cited_paper_id`·`citation_stance` 결정론적 우선순위로 1건만 유지한다. `CONTRASTING` 반박 인용은 `criticalDependency=false`로 판정한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `JdbcCitationSubgraphAdapter` 비대화를 막기 위해 폭발 반경 쿼리를 독립 어댑터로 분리했다(`M-08`).

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `papers`, `citation_edges`(`V8` 역방향 Top-M 인덱스, `V9` 입장 컬럼)를 읽는다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `MAX_IMPACTED_PAPERS = 100`과 `CYCLE` 절을 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`, `NFR-02`)
- `2026-12-28`: CP1 감사 수정 (`F-08`, `F-17`, `F-20`) — 1s 타임아웃 격리, `truncated` 플래그, 결정론적 타이브레이킹, `CONTRASTING` 비위험 판정

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AOU-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcRetractionImpactAdapter.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcRetractionImpactAdapter.java) (`208줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-out`
- **요구사항:** `FR-304`, `NFR-02`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-007`](CL-TRE-DOM-007.md) — 인용 간선의 지지·반박·언급·미분류 입장(Stance) 열거형 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-012`](CL-TRE-DOM-012.md) — 철회·우려 논문의 하위 1~3홉 인용 영향 반경(Blast Radius) 분석 리포트 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-POU-005`](CL-TRE-POU-005.md) — 철회·우려 논문 하위 1~3홉 폭발 반경(FORWARD CTE) 조회 포트 (`dependencytree/port-out`, `code_import`)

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
- [`CL-PPR-AOU-001`](../paper/CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](../paper/CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](../paper/CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-002`](../paper/CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](../paper/CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](../paper/CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 공유 DB 테이블 `citation_edges` (`paper/migration`)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](CL-TRE-AOU-003.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-001`](CL-TRE-SQL-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)
- [`CL-TRE-SQL-002`](CL-TRE-SQL-002.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
