---
id: CL-TRE-AOU-003
feature: dependencytree
layer: adapter-out
file: backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcRelatedWorksAdapter.java
reqs: [FR-304, NFR-02, NFR-05]
pattern: JdbcQueryAdapter
---

# CL-TRE-AOU-003 — JdbcRelatedWorksAdapter

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `TransactionTemplate(readOnly=true, REQUIRES_NEW)` + 단일 400ms 벽시계 예산(`SET LOCAL statement_timeout` 남은 시간 재설정) 가드 아래 Co-citation(Prior Works) 및 Bibliographic Coupling(Derivative Works)을 집계하고 `57014` 타임아웃 또는 예산 소진 시 롤백 완료 후 강등 응답을 반환한다.
- **비책임 (Does NOT Own):** Redis 캐싱 및 HTTP 변환.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 시드 1홉 `LIMIT 50`, 최종 출력 `LIMIT 15`, `RETRACTED`/`EXCLUDED_NOISE`·병합 논문 제외.
- `@Transactional`을 사용하지 않고 `TransactionTemplate`으로 롤백 경계를 분리해 `25P02` 오류를 원천 차단한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `runtime-safety-and-resilience.md` §1 및 `M-03`/`M-08` 규격에 따라 전용 어댑터로 분리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `papers`, `citation_edges` 테이블 및 `idx_citation_edges_reverse_top_m`, `idx_citation_edges_forward_top_m` 인덱스를 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `@Transactional` 내부에 `DataAccessException` `catch`를 추가하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`, `NFR-02`, `NFR-05`)
- `2026-12-28`: CP1 감사 수정 (`F-09`, `F-17`) — 전체 400ms 벽시계 예산 및 nullable `published_year` 안전 처리

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AOU-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcRelatedWorksAdapter.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/out/persistence/JdbcRelatedWorksAdapter.java) (`177줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-out`
- **요구사항:** `FR-304`, `NFR-02`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-011`](CL-TRE-DOM-011.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 결과 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-POU-003`](CL-TRE-POU-003.md) — Co-citation 및 Bibliographic Coupling 연관 논문 조회 포트 (`dependencytree/port-out`, `code_import`)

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
- [`CL-TRE-AOU-005`](CL-TRE-AOU-005.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-001`](CL-TRE-SQL-001.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)
- [`CL-TRE-SQL-002`](CL-TRE-SQL-002.md) — 공유 DB 테이블 `citation_edges` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
