---
feature: ingestion
code: ING
reqs: [FR-102, FR-501, NFR-03, NFR-07]
db_tables: [papers, paper_external_ids, citation_edges]
---

# Feature: `ingestion` Bounded Context

## 1. 도메인 목적과 경계 (Bounded Context Purpose)
- OpenAlex 배치 조회, arXiv Atom 보조 조회, 일일 예산 하드캡(`DailyBudgetTracker`), Snowball 역방향 확장 오케스트레이션, JDBC Batch 멱등 Upsert를 소유한다.
- 제외 범위: 논문 검색 UI/API(`paper`), 저자 관점 LLM 추출(`lens`).

## 2. 소유 도메인 개념 (Owned Domain Concepts)
- `IngestionSummary`, `DailyBudgetTracker`

## 3. 진입/외부 포트 목록 (Inbound & Outbound Ports)
- **Inbound Ports (`port-in`):** `IngestSeedCorpusUseCase`
- **Outbound Ports (`port-out`):** `AcademicBatchSourcePort`, `BulkPaperUpsertPort`

## 4. 타 Feature 허용 계약 (Cross-Feature Contract)
- 타 Feature에 공개 허용되는 패키지: `domain.*`, `application.port.in.*`
- 외부 노출 금지: `adapter.*`, `application.service.*`, `application.port.out.*`

## 5. 소유 데이터베이스 테이블 및 REST 엔드포인트
- **DB Tables (쓰기 공유):** `papers`, `paper_external_ids`, `citation_edges`

## 6. 요구사항 매핑
| 요구사항 ID | 구현 상태 | 관련 Component ID |
| --- | --- | --- |
| `FR-102` | `v1.0` 구현 완료 | `CL-ING-APP-001`, `CL-ING-AOU-001`, `CL-ING-AOU-002`, `CL-ING-AOU-003` |
| `FR-501` | `v1.0` 예산·배치 기반 완료 | `CL-ING-DOM-002`, `CL-ING-AOU-002` |
