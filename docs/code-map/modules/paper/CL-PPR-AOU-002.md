---
id: CL-PPR-AOU-002
feature: paper
layer: adapter-out
file: backend/src/main/java/com/citelens/paper/adapter/out/external/GeminiEmbeddingAdapter.java
reqs: [FR-101, NFR-03, NFR-05]
pattern: ExternalLlmAdapter
---

# CL-PPR-AOU-002 — `GeminiEmbeddingAdapter`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /models/{embeddingModel}:embedContent` (`x-goog-api-key` 헤더, `outputDimensionality=768`) 호출 및 Resilience4j `CircuitBreaker` 기반 장애 격리.
- **비책임 (Does NOT Own):** 벡터 DB 저장, RRF 융합, 키 미설정 시 예외 발생.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `embedQuery` → `RETRIEVAL_QUERY`, `embedDocument` → `RETRIEVAL_DOCUMENT` (최대 4,000자 절삭).
- `GEMINI_API_KEY` 공백, 타임아웃(`1.5s/2.0s`), `429`/`5xx`, 서킷 오픈, 응답 차원 불일치 시 예외 없이 `Optional.empty()`를 반환하며 키 값은 절대 로그에 출력하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `TextEmbeddingPort` 구현 어댑터로 외부 LLM 장애가 검색 가용성을 떨어뜨리지 않도록 `LEXICAL_FALLBACK`과 결합한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-APP-001`(`SearchPapersQueryHandler`)이 `hybrid=true` 요청 시 트랜잭션 밖에서 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- URL 쿼리(`?key=`) 대신 반드시 `x-goog-api-key` 헤더만 사용한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `Stage D (v2.0)` `Gemini Embedding 2` 어댑터 최초 작성 (`FR-101`, `EXP-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-AOU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/adapter/out/external/GeminiEmbeddingAdapter.java`](../../../../backend/src/main/java/com/citelens/paper/adapter/out/external/GeminiEmbeddingAdapter.java) (`129줄`, `java`)
- **Bounded Context / Layer:** `paper` / `adapter-out`
- **요구사항:** `FR-101`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-019`](CL-PPR-DOM-019.md) — 768차원 L2 정규화 임베딩 벡터 불변 값 객체 및 pgvector 리터럴 변환기 (`paper/domain`, `code_import`)
- [`CL-PPR-POU-002`](CL-PPR-POU-002.md) — 질의·문서 텍스트를 768차원 임베딩 벡터로 변환하는 아웃바운드 포트 (`paper/port-out`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
