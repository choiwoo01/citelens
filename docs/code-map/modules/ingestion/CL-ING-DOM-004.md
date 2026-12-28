---
id: CL-ING-DOM-004
feature: ingestion
layer: domain
file: backend/src/main/java/com/citelens/ingestion/domain/CitationStanceClassifier.java
reqs: [FR-303, NFR-07]
pattern: DomainPolicy
---

# CL-ING-DOM-004 — CitationStanceClassifier

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** S2 `intents` 및 인용 문맥 어휘 신호를 분석해 입장(`CONTRASTING` > `SUPPORTING` > `MENTIONING` > `UNCLASSIFIED`), 의도(`METHODOLOGY`/`RESULT`/`BACKGROUND`/`UNKNOWN`), 절삭 문맥을 산출한다.
- **비책임 (Does NOT Own):** 외부 HTTP 호출 및 DB 업데이트.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `classify(intents, rawContexts)`는 `CitationContextSnippet.truncateSnippets`를 거쳐 `M-03` 상한(`<=2개`, 각 `<=500자`, 총 `<=1,000자`)을 항상 보장한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 순수 Java 21 결정론적 DomainPolicy로 외부 LLM 비용 없이 테스트 가능한 입장 분류를 제공한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `IngestionConfig`가 빈으로 조립하고 `EnrichCitationContextsHandler`가 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 반박(`CONTRASTING`) 단서 우선순위를 지지(`SUPPORTING`)보다 높게 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-DOM-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/domain/CitationStanceClassifier.java`](../../../../backend/src/main/java/com/citelens/ingestion/domain/CitationStanceClassifier.java) (`116줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `domain`
- **요구사항:** `FR-303`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-007`](../dependencytree/CL-TRE-DOM-007.md) — 인용 간선의 지지·반박·언급·미분류 입장(Stance) 열거형 (`dependencytree/domain`, `code_import`)
- [`CL-TRE-DOM-008`](../dependencytree/CL-TRE-DOM-008.md) — S2 인용 문맥 스니펫 저장 상한(간선당 2개, 각 500자, 합계 1,000자, JSONB 직렬화 1,180자) 불변식 절삭기 (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-APP-002`](CL-ING-APP-002.md) — 외부 S2 문맥 조회(트랜잭션 분리)·입장 분류·citation_edges 갱신 오케스트레이션 핸들러 (`ingestion/application`)
- [`CL-ING-CFG-001`](CL-ING-CFG-001.md) — 학술 API RestClient, 공유 S2 CircuitBreaker/Bulkhead, 일일 예산 추적기 및 seed-60-papers.json 빈 등록 (`ingestion/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/domain/CitationStanceClassifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/domain/CitationStanceClassifierUnitTest.java)
<!-- AUTO-INDEX:END -->
