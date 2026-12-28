---
id: CL-ING-PIN-002
feature: ingestion
layer: port-in
file: backend/src/main/java/com/citelens/ingestion/application/port/in/EnrichCitationContextsUseCase.java
reqs: [FR-303, NFR-07]
pattern: InboundPort
---

# CL-ING-PIN-002 — EnrichCitationContextsUseCase

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 단일 논문 대상 S2 인용 문맥·입장 보강 유스케이스 인바운드 포트.
- **비책임 (Does NOT Own):** 외부 API 및 SQL 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `enrich(PaperId) -> EnrichResult(paperId, fetchedCount, edgesUpdated, partialFailure)`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 1 UseCase = 1 InboundPort.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `EnrichCitationContextsHandler`가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 없음.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`, `NFR-07`)
- `2026-12-28`: CP1 감사 수정 (`F-05`) — `partialFailure` 결과 필드 추가

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-PIN-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/port/in/EnrichCitationContextsUseCase.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/port/in/EnrichCitationContextsUseCase.java) (`19줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `port-in`
- **요구사항:** `FR-303`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-APP-002`](CL-ING-APP-002.md) — 외부 S2 문맥 조회(트랜잭션 분리)·입장 분류·citation_edges 갱신 오케스트레이션 핸들러 (`ingestion/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarCitationContextIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarCitationContextIntegrationTest.java)
<!-- AUTO-INDEX:END -->
