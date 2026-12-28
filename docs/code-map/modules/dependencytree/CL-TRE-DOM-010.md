---
id: CL-TRE-DOM-010
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/MainPathAnalyzer.java
reqs: [FR-303, NFR-02]
pattern: DomainService
---

# CL-TRE-DOM-010 — MainPathAnalyzer

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 가지치기된 DAG(`<=250노드`, `<=1,000간선`)에서 위상 DP $O(V+E)$로 Search Path Count(SPC)를 계산해 연속 핵심 읽기 주경로(`1~5편`)를 추출한다.
- **비책임 (Does NOT Own):** DB 조회 및 캐시 저장.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `extractMainPath(DependencyTreeGraph)`는 연대순(`citedPaperId -> citingPaperId`) 방향 그래프에서 시드 논문 포함 경로를 우선 선택하며 `SPC_CAP = 1e15`로 오버플로를 방어하고, 최대 5편 초과 시 시드를 포함하는 연속 최고-SPC 슬라이딩 윈도우를 반환한다. 부분 사이클 감지 시 안전하게 시드 단독 반환한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `DependencyTreePruner`(243줄) 비대화를 방지하고 알고리즘을 순수 Java 21 독립 서비스로 분리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `DependencyTreeConfig`에서 빈으로 조립되어 `GetDependencyTreeHandler`가 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 입력 노드/간선 상한(`250`/`1,000`)과 사이클 방어(`guard` Set)를 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`, `NFR-02`)
- `2026-12-28`: CP1 감사 수정 (`F-02`) — 연속 슬라이딩 윈도우, 부분 사이클 차단, 고립 시드 폴백, 250노드 시드 보존, 결정론적 타이브레이킹

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-010`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/MainPathAnalyzer.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/MainPathAnalyzer.java) (`220줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-303`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-APP-001`](CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)
- [`CL-TRE-CFG-001`](CL-TRE-CFG-001.md) — DependencyTreePruner 도메인 정책 빈 조립 (`dependencytree/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java)
<!-- AUTO-INDEX:END -->
