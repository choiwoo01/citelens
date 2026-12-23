---
id: CL-JOB-AIN-003
feature: analysisjob
layer: adapter-in
file: backend/src/main/java/com/citelens/analysisjob/adapter/in/web/OutboxPollingScheduler.java
reqs: [FR-502, NFR-05]
pattern: SchedulerAdapter
---

# CL-JOB-AIN-003 — OutboxPollingScheduler

## 1. 책임과 비책임 경계
- **책임:** `citelens.jobs.poller-enabled=true`일 때 주기적으로 `ProcessOutboxBatchUseCase`를 호출한다.
- **비책임:** 작업 상태 SQL 직접 실행.

## 2. 공개 계약 및 불변식
- 테스트 프로필(`application-test.yml`)에서는 비활성화해 결정론적 통합 테스트를 보장한다.

## 3. 적용 OOP 패턴 및 선택 근거
- SchedulerAdapter (`adapter-in` 구동 어댑터).

## 4. 연관 컴포넌트 상호작용
- `ProcessOutboxBatchUseCase` 호출.

## 5. 수정 시 에이전트 주의사항
- 없음.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-AIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/adapter/in/web/OutboxPollingScheduler.java`](../../../../backend/src/main/java/com/citelens/analysisjob/adapter/in/web/OutboxPollingScheduler.java) (`31줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `adapter-in`
- **요구사항:** `FR-502`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-PIN-003`](CL-JOB-PIN-003.md) — Outbox SKIP LOCKED 배치 소비 및 Lease 만료 회수 인바운드 포트 (`analysisjob/port-in`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
