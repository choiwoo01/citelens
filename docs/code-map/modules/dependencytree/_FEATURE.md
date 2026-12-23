---
feature: dependencytree
code: TRE
reqs: [FR-301, FR-302, NFR-02]
db_tables: [citation_edges]
---

# Feature: `dependencytree` Bounded Context

## 1. 도메인 목적과 경계 (Bounded Context Purpose)
- 시드 논문 기준 선행 참고문헌(Backward Reference) 1~3홉 인용망 탐색, 2단계 가중치 가지치기, 사이클 제거(DAG), 조상 철회/우려/프리프린트 오염 집계 및 추천 읽기 순서 투영과 React Flow/Dagre 시각화를 소유한다.

## 2. 소유 도메인 개념 (Owned Domain Concepts)
- `TreeEdgeRole`, `CandidateEdge`, `CandidateNode`, `DependencyTreeGraph`, `DependencyTreePruner`

## 3. 진입/외부 포트 목록 (Inbound & Outbound Ports)
- **Inbound Ports (`port-in`):** `GetDependencyTreeUseCase`
- **Outbound Ports (`port-out`):** `CitationSubgraphQueryPort`, `DependencyTreeCachePort`

## 4. 타 Feature 허용 계약 (Cross-Feature Contract)
- 타 Feature에 공개 허용되는 패키지: `domain.*`, `application.port.in.*`
- 외부 노출 금지: `adapter.*`, `application.service.*`, `application.port.out.*`

## 5. 소유 데이터베이스 테이블 및 REST 엔드포인트
- **DB Tables:** `citation_edges`
- **REST Endpoints:** `GET /api/v1/papers/{paperId}/dependency-tree`

## 6. 요구사항 매핑
| 요구사항 ID | 구현 상태 | 관련 Component ID |
| --- | --- | --- |
| `FR-301` | 구현 완료 (`v1.1`) | `CL-TRE-DOM-001~005`, `CL-TRE-PIN-001`, `CL-TRE-POU-001~002`, `CL-TRE-APP-001`, `CL-TRE-AOU-001~002`, `CL-TRE-AIN-001~002`, `CL-TRE-CFG-001`, `CL-TRE-MDL-001`, `CL-TRE-API-001`, `CL-TRE-HOK-001`, `CL-TRE-CMP-001`, `CL-TRE-SQL-001` |
| `FR-302` | 구현 완료 (`v1.1`) | `CL-TRE-DOM-004~005`, `CL-TRE-AOU-001`, `CL-TRE-AIN-001~002`, `CL-TRE-MDL-001`, `CL-TRE-HOK-001`, `CL-TRE-CMP-001`, `CL-TRE-SQL-001` |
