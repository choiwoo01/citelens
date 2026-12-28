---
id: CL-PPR-DOM-011
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/NormalizedPaperDraft.java
reqs: [FR-102]
pattern: ValueObject
---

# CL-PPR-DOM-011 — `NormalizedPaperDraft`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 외부 학술 소스에서 정규화된 논문 적재 초안 record.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/paper/domain/NormalizedPaperDraft.java`
- **패턴 / 계층:** `ValueObject` (`paper` / `domain`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `ValueObject` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-PPR-DOM-011`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-102`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-011`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/NormalizedPaperDraft.java`](../../../../backend/src/main/java/com/citelens/paper/domain/NormalizedPaperDraft.java) (`92줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-102`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-003`](CL-PPR-DOM-003.md) — 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-004`](CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-016`](CL-PPR-DOM-016.md) — 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record (`paper/domain`, `declared`)
- [`CL-PPR-DOM-021`](CL-PPR-DOM-021.md) — OpenAlex 저자 메타데이터 및 논문 내 저자 순번 정규화 불변 값 객체 (`paper/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 다중 행 INSERT ... RETURNING, 단건 Advisory Lock 직렬화, 대소문자 무관 병합 멱등 Upsert 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-002`](../ingestion/CL-ING-AOU-002.md) — OpenAlex 파이프 배치 조회 및 SSRF/크기 상한/중앙 Rate Limit·예산 가드 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-003`](../ingestion/CL-ING-AOU-003.md) — arXiv Atom XML 조회 어댑터(SSRF 안전 클라이언트·5MB 상한·중앙 Rate Limiter 3.1초·Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-004`](../ingestion/CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`)
- [`CL-ING-AOU-005`](../ingestion/CL-ING-AOU-005.md) — 다중 행 INSERT ... RETURNING SQL 생성 및 V5 신뢰성 컬럼 PreparedStatement 바인더 (`ingestion/adapter-out`)
- [`CL-ING-AOU-006`](../ingestion/CL-ING-AOU-006.md) — Retraction Watch CSV 로컬 사전 기반 철회·우려 표명 구분 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-007`](../ingestion/CL-ING-AOU-007.md) — DOAJ OA 동료심사 저널 로컬 화이트리스트 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-009`](../ingestion/CL-ING-AOU-009.md) — DBLP CS/AI Spoke 보강 어댑터(DOI 조회·DBLP 별칭·워크숍 분리·CircuitBreaker/Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-010`](../ingestion/CL-ING-AOU-010.md) — Europe PMC BIOMED_HEALTH Spoke 플러그인(PMID/PMCID·MeSH·출판유형·OA JATS 보강) (`ingestion/adapter-out`)
- [`CL-ING-AOU-011`](../ingestion/CL-ING-AOU-011.md) — Semantic Scholar Batch API(x-api-key·1 RPS Lua·Bulkhead·CircuitBreaker) 영향력 인용·OA PDF 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-016`](../ingestion/CL-ING-AOU-016.md) — authors·paper_authors 정렬 배치 Upsert(데드락 방지·ORCID 병합·구 링크 정리) 헬퍼 (`ingestion/adapter-out`)
- [`CL-ING-AOU-018`](../ingestion/CL-ING-AOU-018.md) — XXE 방어·크기 상한·오류 엔트리 거부·ID 일치 검증이 적용된 arXiv Atom XML 파서 (`ingestion/adapter-out`)
- [`CL-ING-APP-001`](../ingestion/CL-ING-APP-001.md) — Snowball 역방향 확장(Batch Coalescing) 및 Hub-and-Spoke 보강 적재 핸들러 (`ingestion/application`)
- [`CL-ING-APP-003`](../ingestion/CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)
- [`CL-ING-POU-001`](../ingestion/CL-ING-POU-001.md) — 외부 학술 API 배치 조회 반부패 계층(ACL) 포트 (`ingestion/port-out`)
- [`CL-ING-POU-002`](../ingestion/CL-ING-POU-002.md) — JDBC Batch 멱등 Upsert 영속화 포트 (`ingestion/port-out`)
- [`CL-ING-POU-003`](../ingestion/CL-ING-POU-003.md) — Hub-and-Spoke 분야별·신뢰성 보강(Enrichment) 어댑터 전략 포트 (`ingestion/port-out`)
- [`CL-ING-POU-009`](../ingestion/CL-ING-POU-009.md) — OpenAlex 미색인 arXiv 논문 폴백 조회 반부패(ACL) 포트 (`ingestion/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
<!-- AUTO-INDEX:END -->
