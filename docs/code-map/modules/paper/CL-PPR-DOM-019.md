---
id: CL-PPR-DOM-019
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/EmbeddingVector.java
reqs: [FR-101, NFR-01]
pattern: ValueObject
---

# CL-PPR-DOM-019 — `EmbeddingVector`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 768차원 임베딩 벡터의 유한값·차원·양의 노름 검증, 자동 L2 정규화, SQL 안전한 `pgvector` 리터럴 직렬화.
- **비책임 (Does NOT Own):** 외부 임베딩 API 통신 및 DB 저장.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `EXPECTED_DIMENSIONS = 768`.
- 컴팩트 생성자에서 방어 복사·유한성 검증·L2 정규화 수행, `values()`도 방어 복사 반환.
- `toPgVectorLiteral()`은 `Locale.ROOT` `%.6f` 포맷으로 `[v0,v1,...]`만 생성(SQL 인젝션 불가).

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 불변 `ValueObject` `record`로 Matryoshka 절단 벡터의 코사인 거리 정합성을 도메인 경계에서 보장한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-POU-002`, `CL-PPR-POU-003`, `CL-PPR-AOU-002`, `CL-PPR-AOU-003`, `CL-PPR-APP-001`이 공유한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `EXPECTED_DIMENSIONS` 변경 시 `V6__add_pgvector_embeddings.sql` 대체 마이그레이션과 `GEMINI_EMBEDDING_DIMENSIONS`를 함께 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `Stage D (v2.0)` 768차원 임베딩 값 객체 최초 작성 (`FR-101`, `EXP-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-019`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/EmbeddingVector.java`](../../../../backend/src/main/java/com/citelens/paper/domain/EmbeddingVector.java) (`79줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-101`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-AOU-002`](CL-PPR-AOU-002.md) — Gemini Embedding 2(embedContent·768d MRL·CircuitBreaker·폴백) 임베딩 어댑터 (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — pgvector Partial HNSW 코사인 거리 기반 Top-K 검색 및 임베딩 저장 어댑터 (`paper/adapter-out`)
- [`CL-PPR-APP-001`](CL-PPR-APP-001.md) — 어휘 Keyset 검색·pgvector+RRF 하이브리드 검색·장애 폴백 유스케이스 핸들러 (`paper/application`)
- [`CL-PPR-APP-002`](CL-PPR-APP-002.md) — 트랜잭션 외부에서 Gemini Embedding 2로 미생성 논문 벡터를 백필·저장하는 핸들러 (`paper/application`)
- [`CL-PPR-APP-004`](CL-PPR-APP-004.md) — 트랜잭션 외부에서 단일 논문 pgvector 임베딩을 생성·저장하는 핸들러 (`paper/application`)
- [`CL-PPR-POU-002`](CL-PPR-POU-002.md) — 질의·문서 텍스트를 768차원 임베딩 벡터로 변환하는 아웃바운드 포트 (`paper/port-out`)
- [`CL-PPR-POU-003`](CL-PPR-POU-003.md) — pgvector 코사인 유사도 Top-K 조회 및 임베딩 저장 아웃바운드 포트 (`paper/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/paper/PaperEmbeddingBackfillIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/paper/PaperEmbeddingBackfillIntegrationTest.java)
- [`backend/src/test/java/com/citelens/paper/PaperHybridSearchAndExp07IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/paper/PaperHybridSearchAndExp07IntegrationTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
