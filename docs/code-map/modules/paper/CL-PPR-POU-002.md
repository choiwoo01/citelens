---
id: CL-PPR-POU-002
feature: paper
layer: port-out
file: backend/src/main/java/com/citelens/paper/application/port/out/TextEmbeddingPort.java
reqs: [FR-101, NFR-05]
pattern: OutboundPort
---

# CL-PPR-POU-002 — `TextEmbeddingPort`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 질의(`RETRIEVAL_QUERY`) 및 문서(`RETRIEVAL_DOCUMENT`) 텍스트를 768차원 `EmbeddingVector`로 변환하는 계약 정의.
- **비책임 (Does NOT Own):** HTTP 통신, 서킷 브레이커, API 키 관리.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 실패·미설정·타임아웃 시 예외를 전파하지 않고 `Optional.empty()`를 반환해 어휘 검색 무중단 폴백(`LEXICAL_FALLBACK`)을 유도한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 헥사고날 아웃바운드 포트로 LLM 벤더(`Gemini Embedding 2`) 의존성을 도메인·애플리케이션에서 격리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-AOU-002`(`GeminiEmbeddingAdapter`)가 구현하고 `CL-PPR-APP-001`(`SearchPapersQueryHandler`)이 트랜잭션 밖에서 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 이 포트 호출을 `@Transactional` 내부에 넣지 않는다(외부 I/O 중 HikariCP 커넥션 점유 금지).

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `Stage D (v2.0)` 임베딩 아웃바운드 포트 최초 작성 (`FR-101`, `EXP-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-POU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/port/out/TextEmbeddingPort.java`](../../../../backend/src/main/java/com/citelens/paper/application/port/out/TextEmbeddingPort.java) (`20줄`, `java`)
- **Bounded Context / Layer:** `paper` / `port-out`
- **요구사항:** `FR-101`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-019`](CL-PPR-DOM-019.md) — 768차원 L2 정규화 임베딩 벡터 불변 값 객체 및 pgvector 리터럴 변환기 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-AOU-002`](CL-PPR-AOU-002.md) — Gemini Embedding 2(embedContent·768d MRL·CircuitBreaker·폴백) 임베딩 어댑터 (`paper/adapter-out`)
- [`CL-PPR-APP-001`](CL-PPR-APP-001.md) — 어휘 Keyset 검색·pgvector+RRF 하이브리드 검색·장애 폴백 유스케이스 핸들러 (`paper/application`)
- [`CL-PPR-APP-002`](CL-PPR-APP-002.md) — 트랜잭션 외부에서 Gemini Embedding 2로 미생성 논문 벡터를 백필·저장하는 핸들러 (`paper/application`)
- [`CL-PPR-APP-004`](CL-PPR-APP-004.md) — 트랜잭션 외부에서 단일 논문 pgvector 임베딩을 생성·저장하는 핸들러 (`paper/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
