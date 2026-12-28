---
id: CL-ING-AOU-014
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/JdbcCitationEdgeContextAdapter.java
reqs: [FR-303, NFR-07]
pattern: JdbcRepositoryAdapter
---

# CL-ING-AOU-014 — JdbcCitationEdgeContextAdapter

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `paper_external_ids`를 단일 `ANY(...)` 배치 쿼리로 매칭하고 `citation_edges`의 `citation_contexts`, `citation_stance`, `intent_type`, `is_influential`, `s2_enriched_at`를 비파괴 갱신한다.
- **비책임 (Does NOT Own):** 외부 S2 API 호출.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 갱신 직전 `CitationContextSnippet.truncateSnippets`로 원문/JSONB 직렬화 상한(`1,180자`)을 재검증하고, `writeContextsJson`의 `1,200자` 초과 방어와 빈 입력 시 기존 문맥·입장 보존(`CASE WHEN`)으로 `V9` 체크 제약 위반 및 재보강 유실을 방지한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 단일 `ANY(...)` 배치 조회 + `ORDER BY CASE id_type WHEN 'S2' THEN 1 WHEN 'DOI' THEN 2 ELSE 3 END, paper_id ASC`로 N+1과 비결정적 `LIMIT 1`을 제거하고 짧은 `@Transactional` 범위를 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `citation_edges`, `paper_external_ids` 테이블 접근.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `s2_enriched_at` 갱신을 누락하면 `idx_citation_edges_s2_pending` 부분 인덱스에 행이 계속 남는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`, `NFR-07`)
- `2026-12-28`: CP1 감사 수정 (`F-01`, `F-03`, `F-04`) — 배치 peer 매칭, 비파괴 재보강, JSONB `1,200자` 가드 추가

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-014`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/JdbcCitationEdgeContextAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/JdbcCitationEdgeContextAdapter.java) (`206줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-303`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-POU-007`](CL-ING-POU-007.md) — 논문 식별자 조회 및 citation_edges 문맥·입장 배치 갱신 영속 포트 (`ingestion/port-out`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-008`](../dependencytree/CL-TRE-DOM-008.md) — S2 인용 문맥 스니펫 저장 상한(간선당 2개, 각 500자, 합계 1,000자, JSONB 직렬화 1,180자) 불변식 절삭기 (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-ING-AOU-001`](CL-ING-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`ingestion/adapter-out`)
- [`CL-ING-AOU-001`](CL-ING-AOU-001.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](CL-ING-AOU-019.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `paper_external_ids` (`lens/adapter-out`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — 공유 DB 테이블 `paper_external_ids` (`paper/migration`)
- [`CL-PPR-SQL-002`](../paper/CL-PPR-SQL-002.md) — 공유 DB 테이블 `paper_external_ids` (`paper/migration`)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 공유 DB 테이블 `citation_edges` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-001`](../dependencytree/CL-TRE-SQL-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)
- [`CL-TRE-SQL-002`](../dependencytree/CL-TRE-SQL-002.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)
- [`CL-TRE-SQL-002`](../dependencytree/CL-TRE-SQL-002.md) — 공유 DB 테이블 `paper_external_ids` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
