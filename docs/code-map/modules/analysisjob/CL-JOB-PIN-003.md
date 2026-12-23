---
id: CL-JOB-PIN-003
feature: analysisjob
layer: port-in
file: backend/src/main/java/com/citelens/analysisjob/application/port/in/ProcessOutboxBatchUseCase.java
reqs: [FR-502, NFR-05]
pattern: InboundPort
---

# CL-JOB-PIN-003 — ProcessOutboxBatchUseCase

## 1. 책임과 비책임 경계
- **책임:** 만료 Lease 회수 및 Outbox 배치 소비 실행 포트.
- **비책임:** 폴링 주기 설정.

## 2. 공개 계약 및 불변식
- `BatchSummary processNextBatch(int maxBatchSize)`.

## 3. 적용 OOP 패턴 및 선택 근거
- InboundPort로 스케줄러와 통합 테스트에서 동일 진입점 호출.

## 4. 연관 컴포넌트 상호작용
- `OutboxPollingScheduler`가 호출하고 `ProcessOutboxBatchHandler`가 구현.

## 5. 수정 시 에이전트 주의사항
- 없음.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-PIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/application/port/in/ProcessOutboxBatchUseCase.java`](../../../../backend/src/main/java/com/citelens/analysisjob/application/port/in/ProcessOutboxBatchUseCase.java) (`17줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `port-in`
- **요구사항:** `FR-502`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-AIN-003`](CL-JOB-AIN-003.md) — Outbox READY 이벤트 주기 폴링 스케줄러(테스트 프로필 비활성) (`analysisjob/adapter-in`)
- [`CL-JOB-APP-003`](CL-JOB-APP-003.md) — Lease 회수·SKIP LOCKED 소비·트랜잭션 외 본문 분석 실행·Fencing 확정 핸들러 (`analysisjob/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java)
<!-- AUTO-INDEX:END -->
