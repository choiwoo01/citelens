---
id: CL-ING-POU-007
feature: ingestion
layer: port-out
file: backend/src/main/java/com/citelens/ingestion/application/port/out/CitationEdgeContextUpdatePort.java
reqs: [FR-303, NFR-07]
pattern: OutboundPort
---

# CL-ING-POU-007 — CitationEdgeContextUpdatePort

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 논문의 외부 ID 조회 및 `citation_edges` 문맥·입장 배치 갱신 영속 포트.
- **비책임 (Does NOT Own):** S2 API 호출 및 어휘 분류.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `resolveS2LookupId()` 우선순위는 `S2` → `DOI:` → `ARXIV:`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 영속 경계를 포트로 분리해 외부 HTTP와 DB 트랜잭션을 완전히 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `JdbcCitationEdgeContextAdapter`가 구현하고 `EnrichCitationContextsHandler`가 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 없음.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-303`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-POU-007`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/port/out/CitationEdgeContextUpdatePort.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/port/out/CitationEdgeContextUpdatePort.java) (`54줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `port-out`
- **요구사항:** `FR-303`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-007`](../dependencytree/CL-TRE-DOM-007.md) — 인용 간선의 지지·반박·언급·미분류 입장(Stance) 열거형 (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-014`](CL-ING-AOU-014.md) — paper_external_ids 기반 peer 논문 매칭 및 citation_edges 문맥·입장 배치 갱신 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-APP-002`](CL-ING-APP-002.md) — 외부 S2 문맥 조회(트랜잭션 분리)·입장 분류·citation_edges 갱신 오케스트레이션 핸들러 (`ingestion/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
