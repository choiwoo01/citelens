---
id: CL-JOB-DOM-004
feature: analysisjob
layer: domain
file: backend/src/main/java/com/citelens/analysisjob/domain/OutboxEvent.java
reqs: [FR-502]
pattern: ValueObject
---

# CL-JOB-DOM-004 — OutboxEvent

## 1. 책임과 비책임 경계
- **책임:** `outbox_events` 행을 표현하는 순수 불변 record.
- **비책임:** SQL 폴링.

## 2. 공개 계약 및 불변식
- `id`, `aggregateType`, `aggregateId`, `eventType`, `payloadJson`, `status`, `createdAt`, `publishedAt`.

## 3. 적용 OOP 패턴 및 선택 근거
- ValueObject `record`.

## 4. 연관 컴포넌트 상호작용
- `JdbcAnalysisJobOutboxAdapter`가 반환하고 `ProcessOutboxBatchHandler`가 소비.

## 5. 수정 시 에이전트 주의사항
- `aggregateId`는 `AnalysisJob.jobId` UUID 문자열.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-DOM-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/domain/OutboxEvent.java`](../../../../backend/src/main/java/com/citelens/analysisjob/domain/OutboxEvent.java) (`24줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `domain`
- **요구사항:** `FR-502`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-AOU-001`](CL-JOB-AOU-001.md) — analysis_jobs·outbox_events 원자 등록·SKIP LOCKED·Lease 회수·Fencing 어댑터 (`analysisjob/adapter-out`)
- [`CL-JOB-APP-003`](CL-JOB-APP-003.md) — Lease 회수·SKIP LOCKED 소비·트랜잭션 외 본문 분석 실행·Fencing 확정 핸들러 (`analysisjob/application`)
- [`CL-JOB-POU-001`](CL-JOB-POU-001.md) — analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트 (`analysisjob/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java)
<!-- AUTO-INDEX:END -->
