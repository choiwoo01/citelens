---
feature: lens
code: LNS
reqs: [FR-401, FR-402, NFR-04, NFR-07]
db_tables: [paper_lenses]
---

# Feature: `lens` Bounded Context

## 1. 도메인 목적과 경계 (Bounded Context Purpose)
- 단일 논문 5축 저자 관점(`FRAMING`, `ASSUMPTIONS`, `POSITIONING`, `TRADEOFFS`, `LIMITATIONS`) 추출 결과 저장, GROBID 문장 ID 기반 원문 근거 검증(`EvidenceVerifier`), `FULL_TEXT_VERIFIED`/`ABSTRACT_ONLY` 신뢰도 배지를 소유한다.

## 2. 소유 도메인 개념 (Owned Domain Concepts)
- *(v1.0~v1.2 구현 예정)* `VerificationStatus` (`Verified | OmittedUnverified`), `PromptVersion`, `QuoteNormalizer`, `SentenceAnchorMatcher`

## 3. 진입/외부 포트 목록 (Inbound & Outbound Ports)
- **Inbound Ports (`port-in`):** *(v1.0~v1.2 예정)* `GetPaperLensUseCase`, `ExtractPaperLensUseCase`
- **Outbound Ports (`port-out`):** *(v1.0~v1.2 예정)* `PaperLensRepositoryPort`, `GrobidParserPort`, `LensLlmPort`

## 4. 타 Feature 허용 계약 (Cross-Feature Contract)
- 타 Feature에 공개 허용되는 패키지: `domain.*`, `application.port.in.*`
- 외부 노출 금지: `adapter.*`, `application.service.*`, `application.port.out.*`

## 5. 소유 데이터베이스 테이블 및 REST 엔드포인트
- **DB Tables:** `paper_lenses`
- **REST Endpoints:** `GET /api/v1/papers/{paperId}/lens`

## 6. 요구사항 매핑
| 요구사항 ID | 구현 상태 | 관련 Component ID |
| --- | --- | --- |
| `FR-401` | DDL 확정 (`Phase 0`) | `CL-LNS-SQL-001` |
| `FR-402` | DDL 확정 (`Phase 0`) | `CL-LNS-SQL-001` |
