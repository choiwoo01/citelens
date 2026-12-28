---
id: CL-ING-POU-006
feature: ingestion
layer: port-out
file: backend/src/main/java/com/citelens/ingestion/application/port/out/CitationContextSourcePort.java
reqs: [FR-303, NFR-05]
pattern: OutboundPort
---

# CL-ING-POU-006 — CitationContextSourcePort

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 외부 학술 API에서 단일 논문의 참조·인용 문맥을 조회하는 ACL 아웃바운드 포트.
- **비책임 (Does NOT Own):** HTTP·Rate Limit·Resilience4j 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `fetchContextsForPaper(s2LookupId, includeReferences, includeCitations) -> FetchOutcome(contexts, partialFailure)`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 반부패 계층 포트로 외부 API 스키마 변경을 어댑터 내부로 격리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `SemanticScholarCitationContextAdapter`가 구현하고 `EnrichCitationContextsHandler`가 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 없음.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`, `NFR-05`)
- `2026-12-28`: CP1 감사 수정 (`F-05`) — `FetchOutcome.partialFailure` 반환 타입 확장

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-POU-006`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/port/out/CitationContextSourcePort.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/port/out/CitationContextSourcePort.java) (`42줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `port-out`
- **요구사항:** `FR-303`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-013`](CL-ING-AOU-013.md) — Semantic Scholar /references·/citations 인용 문맥 조회 어댑터(공유 CB/Bulkhead·외부 RateLimit) (`ingestion/adapter-out`)
- [`CL-ING-APP-002`](CL-ING-APP-002.md) — 외부 S2 문맥 조회(트랜잭션 분리)·입장 분류·citation_edges 갱신 오케스트레이션 핸들러 (`ingestion/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
