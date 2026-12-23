---
feature: analysisjob
code: JOB
reqs: [FR-502, NFR-03, NFR-05]
db_tables: [analysis_jobs, outbox_events]
---

# Feature: `analysisjob` Bounded Context

## 1. 도메인 목적과 경계 (Bounded Context Purpose)
- 비동기 저자 관점 분석 요청의 멱등 등록(DB Unique + Redis Short-Lock), 작업 임대(`locked_until` Lease), Fencing 조건 갱신, 지수 백오프(`10s→30s→90s`) 재시도, DLQ 격리, Transactional Outbox(`FOR UPDATE SKIP LOCKED`) 소비를 소유한다.

## 2. 소유 도메인 개념 (Owned Domain Concepts)
- `JobStatus`, `TargetMode`, `AnalysisJob` (Explicit State Machine + FailureTransition), `OutboxEvent`

## 3. 진입/외부 포트 목록 (Inbound & Outbound Ports)
- **Inbound Ports (`port-in`):** `EnqueueLensAnalysisJobUseCase`, `GetAnalysisJobStatusUseCase`, `ProcessOutboxBatchUseCase`
- **Outbound Ports (`port-out`):** `AnalysisJobRepositoryPort`, `JobShortLockPort`

## 4. 타 Feature 허용 계약 (Cross-Feature Contract)
- 타 Feature에 공개 허용되는 패키지: `domain.*`, `application.port.in.*`
- 외부 노출 금지: `adapter.*`, `application.service.*`, `application.port.out.*`
- 타 Feature 의존: `lens.application.port.in.RunFullTextLensUseCase`, `paper.domain.ReviewStatus`, `shared.*`

## 5. 소유 데이터베이스 테이블 및 REST 엔드포인트
- **DB Tables:** `analysis_jobs`, `outbox_events`
- **REST Endpoints:** `POST /api/v1/papers/{paperId}/lens/jobs` (`lens` 컨트롤러에서 위임), `GET /api/v1/jobs/{jobId}`

## 6. 요구사항 매핑
| 요구사항 ID | 구현 상태 | 관련 Component ID |
| --- | --- | --- |
| `FR-502` | 구현 완료 (`v1.2`) | `CL-JOB-DOM-001~004`, `CL-JOB-PIN-001~003`, `CL-JOB-POU-001~002`, `CL-JOB-APP-001~003`, `CL-JOB-AOU-001~002`, `CL-JOB-AIN-001~003`, `CL-JOB-CFG-001`, `CL-JOB-SQL-001` |
