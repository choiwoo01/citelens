---
id: CL-PPR-POU-004
feature: paper
layer: port-out
file: backend/src/main/java/com/citelens/paper/application/port/out/MaterializedViewRefreshPort.java
reqs: [FR-101, NFR-08]
pattern: OutboundPort
---

# CL-PPR-POU-004 — `MaterializedViewRefreshPort`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 중첩 리프레시 방지 락을 포함한 `Materialized View CONCURRENTLY` 갱신 아웃바운드 포트.
- **비책임 (Does NOT Own):** HTTP 오류 코드(`409`) 변환 및 경과 시간 측정.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 다른 실행자가 락을 보유 중이면 블로킹하지 않고 `Optional.empty()`를 반환한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 도메인/애플리케이션 계층이 JDBC `Connection`·PostgreSQL `pg_try_advisory_lock`에 의존하지 않도록 포트로 격리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-APP-003`이 호출하고 `CL-PPR-AOU-005`가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 신규 MV 추가 시 `V8` 이후 마이그레이션의 순수 컬럼 `UNIQUE INDEX` 존재 여부를 먼저 확인한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `v2.1 (Stage 2)` 최초 작성 (`M-02`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-POU-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/port/out/MaterializedViewRefreshPort.java`](../../../../backend/src/main/java/com/citelens/paper/application/port/out/MaterializedViewRefreshPort.java) (`20줄`, `java`)
- **Bounded Context / Layer:** `paper` / `port-out`
- **요구사항:** `FR-101`, `NFR-08`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-AOU-005`](CL-PPR-AOU-005.md) — 단일 JDBC 커넥션 pg_try_advisory_lock 기반 Materialized View 무중단 리프레시 어댑터 (`paper/adapter-out`)
- [`CL-PPR-APP-003`](CL-PPR-APP-003.md) — Materialized View 무중단 동시 리프레시 유스케이스 핸들러(락 경합 시 409) (`paper/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
