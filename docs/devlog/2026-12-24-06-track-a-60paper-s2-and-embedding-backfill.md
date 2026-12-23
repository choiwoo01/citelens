# 2026-12-24 (06) — Track A: 60편+1홉 실데이터 확장 · `S2_API_KEY` 보강 · `pgvector` 임베딩 백필

- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 마일스톤:** `v2.0` 실데이터 데모 완성 (Track A)
- **관련 요구사항:** `FR-101`, `FR-102`, `FR-501`, `NFR-01`, `NFR-03`, `NFR-05`

---

## 1. 작업 목표
- 기존 10편 소규모 DB를 `seed-60-papers.json` **4개 분야 전체 60편 + 1홉(`max-refs=5`)**으로 확장해 실제 Semantic Scholar(`S2_API_KEY`) 보강 동작을 검증한다.
- 미생성 논문 벡터를 `gemini-embedding-2` (768d)로 일괄 백필하는 **`POST /api/v1/admin/embeddings/backfill`** 유스케이스와 스크립트를 추가해 실제 논문 대상 **의미 하이브리드(RRF)** 검색을 활성화한다.

---

## 2. 채팅 Q&A 및 의사결정 로그
- **사용자 결정:** *"Semantic Scholar API 키는 넣어 놨어. A(60편 확장 + 임베딩 백필) → D(UI 폴리싱) → B(README 마감) 순으로 우선하고 클라우드 배포는 나중에 고민할게."*
- **설계 결정:**
  - `BackfillPaperEmbeddingsHandler`(`CL-PPR-APP-002`)는 외부 Gemini HTTP I/O 동안 DB 커넥션을 점유하지 않도록 **`@Transactional`을 의도적으로 배제**.
  - 운영(Cloud Run) 오남용 방지를 위해 `SeedIngestionController`와 동일하게 `MANUAL_INGESTION_ENABLED` 토글(`false` 시 `403 FORBIDDEN`) 적용.
  - `GeminiEmbeddingAdapter` read timeout을 `2s → 4s`로 완화해 배치 백필 시 오탐 타임아웃 방지.
  - 60편 일괄 단일 요청 타임아웃을 피하기 위해 도메인별 15편씩 4회 순차 적재.

---

## 3. 구현 및 변경 내역
- **신규 컴포넌트 (`paper`):**
  - `BackfillPaperEmbeddingsUseCase.java` (`CL-PPR-PIN-002`) + 문서 카드
  - `BackfillPaperEmbeddingsHandler.java` (`CL-PPR-APP-002`) + 문서 카드
  - `PaperEmbeddingAdminController.java` (`CL-PPR-AIN-003`) + 문서 카드
- **갱신:** `PaperVectorSearchPort.java`, `JdbcPaperVectorSearchAdapter.java`, `GeminiEmbeddingAdapter.java`, `docs/api/openapi.yaml`
- **스크립트 & 테스트:** `scripts/backfill-embeddings.sh` (`chmod +x`), `PaperEmbeddingBackfillIntegrationTest.java` (WireMock `embedContent` + `Testcontainers` `pgvector` 검증 + `400` 경계 검증)

---

## 4. 검증 및 수치
- **거버넌스 · 테스트:**
  - `validate_code_rules.py --strict` · `index_codebase.py --check`: **`182/182` 컴포넌트**, 위반/드리프트 `0건`
  - Backend: `clean bootJar test --no-daemon` **`84/84 passed` (`31s`, `ArchUnit 10/10`)**
  - `citelens-api`: **`Healthy` (`6.3s`)**
- **실데이터 적재 · S2 보강 · 임베딩 백필 · RRF 비교 — 상세: [리포트 03](../../benchmarks/2026-12-24-03-real-corpus-s2-and-hybrid-backfill.md):**
  - 고유 논문 **`333편`**, 실제 인용 간선 **`1,256건`**, **`VERIFIED_HIGH` 210 / `PEER_REVIEWED` 57 / `PREPRINT` 66**
  - **`S2` 보강 성공:** **`218 / 333편 (65.5%)`** (`OPENALEX` 333, `DOI` 198, `ARXIV` 106, `PMID/PMCID` 1)
  - **임베딩 백필:** **`333 / 333 (100%, failed=0, remaining=0)`**, 총 **`2m 20s`** (`7배치`)
  - **`LEXICAL` → `HYBRID_RRF`:** `0건 → 5건`(`FlashAttention`, `FlashAttention-2`, `Speculative Decoding`), `1건 → 5건`(`Corrective RAG`, `Self-RAG`, `REALM`, `HyDE`), `2건 → 5건`(`PagedAttention`, `GQA`, `Ring Attention`)

---

## 5. 다음 작업 (Next Step)
- [ ] Track D: UI 디자인 시스템(`frontend/src/styles/citelens.css`) 및 전 패널 레이아웃·타이포그래피·배지·반응형 폴리싱
- [ ] Track B: `README.md` 포트폴리오 수치·워크플로우·실데이터 리포트 최종 마감
