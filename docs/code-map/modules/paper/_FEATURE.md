---
feature: paper
code: PPR
reqs: [FR-101, FR-102, NFR-01, NFR-07]
db_tables: [papers, paper_external_ids]
---

# Feature: `paper` Bounded Context

## 1. 도메인 목적과 경계 (Bounded Context Purpose)
- 논문 정규화 메타데이터(`papers`), 외부 식별자 별칭 병합(`paper_external_ids`), 복합 고급 필터 검색(`FR-101`), Keyset(커서) 페이징을 소유한다.
- 제외 범위: 자연어 프리셋 추천·Dry-Run 완화(`filterassist`), 인용 그래프 탐색(`dependencytree`), 저자 관점 분석(`lens`).

## 2. 소유 도메인 개념 (Owned Domain Concepts)
- *(v1.0 구현 예정)* `CanonicalPaperId`, `Doi`, `ArxivId`, `VenueTier`, `PaperFilterCriteria`, `KeysetCursor`

## 3. 진입/외부 포트 목록 (Inbound & Outbound Ports)
- **Inbound Ports (`port-in`):** *(v1.0 예정)* `SearchPapersUseCase`, `MergePaperAliasesUseCase`
- **Outbound Ports (`port-out`):** *(v1.0 예정)* `PaperSearchQueryPort`, `BulkPaperUpsertPort`

## 4. 타 Feature 허용 계약 (Cross-Feature Contract)
- 타 Feature에 공개 허용되는 패키지: `domain.*`, `application.port.in.*`
- 외부 노출 금지: `adapter.*`, `application.service.*`, `application.port.out.*`

## 5. 소유 데이터베이스 테이블 및 REST 엔드포인트
- **DB Tables:** `papers`, `paper_external_ids`
- **REST Endpoints:** `GET /api/v1/papers`

## 6. 요구사항 매핑
| 요구사항 ID | 구현 상태 | 관련 Component ID |
| --- | --- | --- |
| `FR-101` | DDL 확정 (`Phase 0`) | `CL-PPR-SQL-001` |
| `FR-102` | DDL 확정 (`Phase 0`) | `CL-PPR-SQL-001` |
