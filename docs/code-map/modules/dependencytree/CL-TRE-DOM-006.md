---
id: CL-TRE-DOM-006
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/TreeDirection.java
reqs: [FR-301, FR-302]
pattern: ValueEnum
---

# CL-TRE-DOM-006 — TreeDirection

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 인용 의존성 트리 탐색 방향(`BACKWARD`: 선행 근거, `FORWARD`: 후속 인용) 값을 순수 Java 열거형으로 정의한다.
- **비책임 (Does NOT Own):** SQL 재귀 방향 분기, Redis 캐시 키 생성, HTTP 기본값 매핑은 각 어댑터·핸들러·컨트롤러에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 타입:** `TreeDirection { BACKWARD, FORWARD }`
- **불변식 (Invariants):** 기본 방향은 항상 `BACKWARD`(하위 호환)로 취급한다.
- **실패 / 예외 정책:** 잘못된 요청 문자열은 Spring 바인딩/예외 핸들러에서 RFC 7807 `400`으로 변환된다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Value Enum (`pure Java 21`)
- **선택 이유:** `boolean isForward` 플래그 대신 명시적 도메인 열거형을 사용해 호출부 가독성과 캐시 키 안전성을 높인다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `DependencyTreeGraph`, `DependencyTreePruner`, `CitationSubgraphQueryPort`, `DependencyTreeCachePort`, `GetDependencyTreeUseCase`, `DependencyTreeController`가 공통 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 신규 방향 추가 시 `JdbcCitationSubgraphAdapter` SQL 분기, `DependencyTreePruner` child/rank 규칙, `openapi.yaml` enum을 함께 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 최초 작성 (`FR-301`, `FR-302`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-006`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/TreeDirection.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/TreeDirection.java) (`16줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-301`, `FR-302`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-002`](CL-TRE-AIN-002.md) — 선행 의존성 트리 DAG 및 오염 경고 조회 REST 컨트롤러 (`dependencytree/adapter-in`)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 역방향 커버링 인덱스 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-002`](CL-TRE-AOU-002.md) — 의존성 트리 서브그래프 Redis JSON 캐시 어댑터(장애 시 Bypass) (`dependencytree/adapter-out`)
- [`CL-TRE-APP-001`](CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-005`](CL-TRE-DOM-005.md) — 시드 맥락 재가중치·전순서 사이클 제거·PRIMARY/CROSS_LINK 투영·오염 집계기 (`dependencytree/domain`)
- [`CL-TRE-PIN-001`](CL-TRE-PIN-001.md) — 선행 의존성 트리 DAG 조회 유스케이스 인바운드 포트 (`dependencytree/port-in`)
- [`CL-TRE-POU-001`](CL-TRE-POU-001.md) — WITH RECURSIVE ... CYCLE 기반 후보 서브그래프·공통 인용 조회 포트 (`dependencytree/port-out`)
- [`CL-TRE-POU-002`](CL-TRE-POU-002.md) — 의존성 트리 서브그래프 Redis 캐시 아웃바운드 포트 (`dependencytree/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java)
<!-- AUTO-INDEX:END -->
