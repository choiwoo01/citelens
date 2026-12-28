---
id: CL-ING-APP-002
feature: ingestion
layer: application
file: backend/src/main/java/com/citelens/ingestion/application/service/EnrichCitationContextsHandler.java
reqs: [FR-303, NFR-05, NFR-07]
pattern: UseCaseHandler
---

# CL-ING-APP-002 — EnrichCitationContextsHandler

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 외부 ID 조회 → S2 문맥 조회(**비-트랜잭션**) → 입장 분류 → DB 갱신 오케스트레이션.
- **비책임 (Does NOT Own):** HTTP·SQL 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 단일 공개 메서드 `enrich(PaperId)`. 외부 HTTP 호출 중 DB 커넥션을 점유하지 않도록 `@Transactional`을 선언하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 1 UseCase = 1 Handler + 트랜잭션/외부 I/O 경계 분리.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CitationEdgeContextUpdatePort`, `CitationContextSourcePort`, `CitationStanceClassifier`를 조합한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 핸들러 메서드에 `@Transactional`을 추가하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`, `NFR-05`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-APP-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/service/EnrichCitationContextsHandler.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/service/EnrichCitationContextsHandler.java) (`68줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `application`
- **요구사항:** `FR-303`, `NFR-05`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-DOM-004`](CL-ING-DOM-004.md) — Semantic Scholar intents 및 단어 경계·부정 회피 정규식 기반 지지·반박·언급 결정론적 분류기 (`ingestion/domain`, `code_import`)
- [`CL-ING-PIN-002`](CL-ING-PIN-002.md) — 단일 논문 대상 Semantic Scholar 인용 문맥·입장 보강 유스케이스 포트 (`ingestion/port-in`, `code_import`)
- [`CL-ING-POU-006`](CL-ING-POU-006.md) — 외부 학술 API(Semantic Scholar) 인용·참조 문맥 조회 반부패 포트(부분 실패 신호 포함) (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-007`](CL-ING-POU-007.md) — 논문 식별자 조회 및 citation_edges 문맥·입장 배치 갱신 영속 포트 (`ingestion/port-out`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
