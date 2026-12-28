---
id: CL-TRE-DOM-007
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/CitationStance.java
reqs: [FR-303]
pattern: ValueEnum
---

# CL-TRE-DOM-007 — CitationStance

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 인용 간선 입장(`SUPPORTING`, `CONTRASTING`, `MENTIONING`, `UNCLASSIFIED`) 열거형 및 안전한 문자열 파싱(`fromString`).
- **비책임 (Does NOT Own):** 어휘 기반 입장 분류(`CitationStanceClassifier`).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 알 수 없거나 빈 문자열은 항상 `UNCLASSIFIED`로 안전 강등한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 순수 Java 21 ValueEnum으로 Feature 간(`ingestion` → `dependencytree.domain`) 안전하게 공유한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CandidateEdge`, `DependencyTreeGraph.TreeEdge`, `RetractionImpactReport`, `CitationStanceClassifier`가 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- enum 값 변경 시 `V9` 체크 제약과 `openapi.yaml`, `treeTypes.ts`를 함께 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-007`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/CitationStance.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/CitationStance.java) (`31줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-303`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-DOM-004`](../ingestion/CL-ING-DOM-004.md) — Semantic Scholar intents 및 단어 경계·부정 회피 정규식 기반 지지·반박·언급 결정론적 분류기 (`ingestion/domain`)
- [`CL-ING-POU-007`](../ingestion/CL-ING-POU-007.md) — 논문 식별자 조회 및 citation_edges 문맥·입장 배치 갱신 영속 포트 (`ingestion/port-out`)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 정밀 절삭 감지 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](CL-TRE-AOU-005.md) — statement_timeout(1s)·truncated 가드 기반 FORWARD 1~3홉 철회 영향 반경(<=100편) 집계 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-DOM-002`](CL-TRE-DOM-002.md) — DB 재귀 CTE 1차 추출 후보 인용 간선 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-004`](CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-012`](CL-TRE-DOM-012.md) — 철회·우려 논문의 하위 1~3홉 인용 영향 반경(Blast Radius) 분석 리포트 불변 record (`dependencytree/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/domain/CitationStanceClassifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/domain/CitationStanceClassifierUnitTest.java)
- [`frontend/src/features/dependencytree/components/TreeEdgeContextCard.test.tsx`](../../../../frontend/src/features/dependencytree/components/TreeEdgeContextCard.test.tsx)
<!-- AUTO-INDEX:END -->
