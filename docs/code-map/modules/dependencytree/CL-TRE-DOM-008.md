---
id: CL-TRE-DOM-008
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/CitationContextSnippet.java
reqs: [FR-303, NFR-07]
pattern: DomainInvariant
---

# CL-TRE-DOM-008 — CitationContextSnippet

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `M-03`/`NFR-07` 저작권·용량 상한(간선당 최대 2개 스니펫, 각 500자, 총 1,000자) 절삭 불변식 강제.
- **비책임 (Does NOT Own):** JSON 직렬화 및 DB 영속화.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `truncateSnippets(List<String>)`: 연속 공백 정규화 후 `size <= 2`, 각 원소 `<= 500자`, 합계 `<= 1,000자`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 단일 순수 도메인 유틸리티로 적재·조회 양측에서 동일 상한 불변식을 재사용한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CitationStanceClassifier`, `JdbcCitationEdgeContextAdapter`, `JdbcCitationSubgraphAdapter`가 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `MAX_TOTAL_CHARS` 상향 시 `V9` `chk_citation_edges_contexts_cap` CHECK 제약(1,200자)을 함께 검토한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-008`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/CitationContextSnippet.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/CitationContextSnippet.java) (`51줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-303`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-014`](../ingestion/CL-ING-AOU-014.md) — paper_external_ids 기반 peer 논문 매칭 및 citation_edges 문맥·입장 배치 갱신 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-DOM-004`](../ingestion/CL-ING-DOM-004.md) — Semantic Scholar intents 및 인용 문맥 어휘 신호 기반 지지·반박·언급 결정론적 분류기 (`ingestion/domain`)
- [`CL-TRE-AOU-001`](CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 역방향 커버링 인덱스 조회 어댑터 (`dependencytree/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/domain/CitationStanceClassifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/domain/CitationStanceClassifierUnitTest.java)
<!-- AUTO-INDEX:END -->
