---
id: CL-TRE-AOU-001
feature: dependencytree
layer: adapter-out
file: backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcCitationSubgraphAdapter.java
reqs: [FR-301, FR-302, NFR-02]
pattern: JdbcRecursiveCteAdapter
---

# CL-TRE-AOU-001 — `JdbcCitationSubgraphAdapter`

## 1. 책임과 비책임 경계
- **책임:** PostgreSQL 16 `WITH RECURSIVE ... CYCLE` + `CROSS JOIN LATERAL`(홉당 `25/6/3` 상한) 단일 CTE로 후보 간선을 뽑고, 노드 배치 조회 및 역방향 커버링 인덱스 공통 인용 집계를 수행한다.
- **비책임:** 전순서 사이클 제거·최종 점수화·`PRIMARY`/`CROSS_LINK` 태깅.

## 2. 공개 계약 및 불변식
- 최대 3개의 SQL 왕복(재귀 CTE + 노드 배치 + Co-citation)으로 허브 논문 폭발을 차단한다(`EXP-03`).

## 3. 적용 OOP 패턴 및 선택 근거
- 명시적 JDBC 쿼리로 `idx_citation_edges_forward_top_m` 및 `idx_citation_edges_reverse_covering` 인덱스를 정확히 타도록 보장한다.

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-POU-001` 구현체. `papers`, `citation_edges` 테이블 참조.

## 5. 수정 시 에이전트 주의사항
- CTE 내부에서 `cited_paper_id <> seed`를 걸면 상호 순환 간선이 `DependencyTreePruner`의 `cycleRemovedCount` 집계에서 누락되므로 도메인 계층에서 제거한다.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성
- `2026-12-28`: Stage 3 (`v2.2`) `citation_stance`·`citation_contexts` JSON 조회 및 `hubPruned`/`depthLimitReached` 절삭 신호 반환 추가 (`FR-303`, `FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AOU-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcCitationSubgraphAdapter.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcCitationSubgraphAdapter.java) (`214줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-out`
- **요구사항:** `FR-301`, `FR-302`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-013`](../paper/CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-002`](CL-TRE-DOM-002.md) — DB 재귀 CTE 1차 추출 후보 인용 간선 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-003`](CL-TRE-DOM-003.md) — DB 재귀 CTE 후보 노드 메타데이터(동료심사 상태·FWCI 포함) 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-006`](CL-TRE-DOM-006.md) — 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-007`](CL-TRE-DOM-007.md) — 인용 간선의 지지·반박·언급·미분류 입장(Stance) 열거형 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-008`](CL-TRE-DOM-008.md) — S2 인용 문맥 스니펫 저장 상한(간선당 2개, 각 500자, 합계 1,000자, JSONB 직렬화 1,180자) 불변식 절삭기 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-POU-001`](CL-TRE-POU-001.md) — WITH RECURSIVE ... CYCLE 기반 후보 서브그래프·공통 인용 조회 포트 (`dependencytree/port-out`, `code_import`)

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
- [`CL-TRE-AOU-003`](CL-TRE-AOU-003.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](CL-TRE-AOU-005.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-001`](CL-TRE-SQL-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)
- [`CL-TRE-SQL-002`](CL-TRE-SQL-002.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
