---
id: CL-PPR-AOU-005
feature: paper
layer: adapter-out
file: backend/src/main/java/com/citelens/paper/adapter/out/persistence/JdbcMaterializedViewRefreshAdapter.java
reqs: [FR-101, NFR-08]
pattern: JdbcRepositoryAdapter
---

# CL-PPR-AOU-005 — `JdbcMaterializedViewRefreshAdapter`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 단일 JDBC `Connection`에서 `pg_try_advisory_lock(hashtext('citelens_mv_refresh'))` → `REFRESH MATERIALIZED VIEW CONCURRENTLY` 2종 → 행 수 집계 → `pg_advisory_unlock` 해제 수행.
- **비책임 (Does NOT Own):** HTTP 권한 제어 및 `409 Conflict` 예외 매핑.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 세션 수준 advisory lock은 반드시 동일 `ConnectionCallback` 커넥션에서 획득·해제해 HikariCP 풀 반환 시 락 누수를 차단한다.
- `autoCommit=true` 상태에서 실행 후 기존 상태를 복원한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `JdbcTemplate.execute(ConnectionCallback)`로 풀링 환경의 세션 락 불일치를 원천 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-POU-004`를 구현하며 `mv_paper_facet_stats`, `mv_citation_hub_stats`를 갱신한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `@Transactional`을 추가하면 트랜잭션 내부에서 `REFRESH ... CONCURRENTLY` 및 세션 락 동작이 꼬일 수 있으므로 붙이지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `v2.1 (Stage 2)` 최초 작성 (`M-02`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-AOU-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/adapter/out/persistence/JdbcMaterializedViewRefreshAdapter.java`](../../../../backend/src/main/java/com/citelens/paper/adapter/out/persistence/JdbcMaterializedViewRefreshAdapter.java) (`97줄`, `java`)
- **Bounded Context / Layer:** `paper` / `adapter-out`
- **요구사항:** `FR-101`, `NFR-08`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-POU-004`](CL-PPR-POU-004.md) — advisory lock 기반 Materialized View CONCURRENTLY 리프레시 아웃바운드 포트 (`paper/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-PPR-SQL-005`](CL-PPR-SQL-005.md) — 공유 DB 테이블 `mv_citation_hub_stats` (`paper/migration`)
- [`CL-PPR-SQL-005`](CL-PPR-SQL-005.md) — 공유 DB 테이블 `mv_paper_facet_stats` (`paper/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
