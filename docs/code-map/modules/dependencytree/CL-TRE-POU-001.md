---
id: CL-TRE-POU-001
feature: dependencytree
layer: port-out
file: backend/src/main/java/com/citelens/dependencytree/application/port/out/CitationSubgraphQueryPort.java
reqs: [FR-301, FR-302, NFR-02]
pattern: OutboundPort
---

# CL-TRE-POU-001 — `CitationSubgraphQueryPort`

## 1. 책임과 비책임 경계
- **책임:** 시드 논문 기준 1~3홉 후보 간선·노드·공통 인용 건수 조회 포트 정의.
- **비책임:** 가지치기·사이클 제거 로직.

## 2. 공개 계약 및 불변식
- `fetchCandidateSubgraph(PaperId seedPaperId, int hops)` -> 시드 부재 시 `Optional.empty()`.

## 3. 적용 OOP 패턴 및 선택 근거
- 저장소(PostgreSQL CTE vs 향후 Neo4j) 교체 시 도메인/핸들러 수정 없이 어댑터만 바꾼다(`ADR-001`).

## 4. 연관 컴포넌트 상호작용
- `CL-TRE-APP-001`이 호출하고 `CL-TRE-AOU-001`이 구현한다.

## 5. 수정 시 에이전트 주의사항
- N+1 앱 재귀 금지.

## 6. 변경 이력
- `2026-12-23`: Stage B 최초 작성
- `2026-12-28`: Stage 3 (`v2.2`) CTE 절삭 신호(`hubPruned`, `depthLimitReached`) 포함 반환 계약 확장 (`FR-303`, `FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-POU-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/application/port/out/CitationSubgraphQueryPort.java`](../../../../backend/src/main/java/com/citelens/dependencytree/application/port/out/CitationSubgraphQueryPort.java) (`41줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `port-out`
- **요구사항:** `FR-301`, `FR-302`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-002`](CL-TRE-DOM-002.md) — DB 재귀 CTE 1차 추출 후보 인용 간선 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-003`](CL-TRE-DOM-003.md) — DB 재귀 CTE 후보 노드 메타데이터(동료심사 상태·FWCI 포함) 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-006`](CL-TRE-DOM-006.md) — 의존성 트리 탐색 방향(BACKWARD 선행 근거, FORWARD 후속 인용) 열거형 (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 역방향 커버링 인덱스 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-APP-001`](CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
