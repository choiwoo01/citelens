---
id: CL-PPR-PIN-003
feature: paper
layer: port-in
file: backend/src/main/java/com/citelens/paper/application/port/in/RefreshMaterializedViewsUseCase.java
reqs: [FR-101, NFR-08]
pattern: InboundPort
---

# CL-PPR-PIN-003 — `RefreshMaterializedViewsUseCase`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 패싯 및 인용 허브 `Materialized View` 동시 리프레시 유스케이스 계약과 결과 `record`.
- **비책임 (Does NOT Own):** PostgreSQL advisory lock 획득 및 HTTP 매핑.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `refreshAll()` 호출 시 `mv_paper_facet_stats`, `mv_citation_hub_stats`를 무중단 리프레시하고 행 수와 소요 시간(ms)을 반환한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `1 UseCase = 1 Inbound Port` 원칙으로 관리 컨트롤러(`CL-PPR-AIN-004`)와 핸들러(`CL-PPR-APP-003`)를 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-AIN-004`가 호출하고 `CL-PPR-APP-003`이 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `Result` 필드는 `docs/api/openapi.yaml`의 `MaterializedViewRefreshResponse`와 1:1 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `v2.1 (Stage 2)` 최초 작성 (`M-02`, `M-08`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-PIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/port/in/RefreshMaterializedViewsUseCase.java`](../../../../backend/src/main/java/com/citelens/paper/application/port/in/RefreshMaterializedViewsUseCase.java) (`24줄`, `java`)
- **Bounded Context / Layer:** `paper` / `port-in`
- **요구사항:** `FR-101`, `NFR-08`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-AIN-004`](CL-PPR-AIN-004.md) — 패싯·인용 허브 Materialized View 무중단 리프레시 수동 트리거 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-APP-003`](CL-PPR-APP-003.md) — Materialized View 무중단 동시 리프레시 유스케이스 핸들러(락 경합 시 409) (`paper/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
