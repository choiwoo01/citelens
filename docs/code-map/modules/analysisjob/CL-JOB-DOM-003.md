---
id: CL-JOB-DOM-003
feature: analysisjob
layer: domain
file: backend/src/main/java/com/citelens/analysisjob/domain/AnalysisJob.java
reqs: [FR-502, NFR-03, NFR-05]
pattern: DomainAggregate
---

# CL-JOB-DOM-003 — AnalysisJob

## 1. 책임과 비책임 경계
- **책임:** 비동기 분석 작업 상태 불변 record 및 지수 백오프(`10s→30s→90s`)·최대 재시도 초과 시 `DLQ` 전이 규칙.
- **비책임:** DB UPDATE 실행.

## 2. 공개 계약 및 불변식
- `computeFailureTransition(maxRetries, errorCode, errorDetail, now)`: 1차 10s, 2차 30s, 3차 90s, 4차(초과) `DLQ`.

## 3. 적용 OOP 패턴 및 선택 근거
- 순수 Java 불변 DomainAggregate로 재시도·DLQ 로직을 DB 없이 단위 테스트 가능하게 분리.

## 4. 연관 컴포넌트 상호작용
- `ProcessOutboxBatchHandler`, `JdbcAnalysisJobOutboxAdapter`, `JobStatusResponseDto`가 소비.

## 5. 수정 시 에이전트 주의사항
- `BASE_BACKOFF_SECONDS` 변경 시 `ADR-003`과 동기화.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-DOM-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/domain/AnalysisJob.java`](../../../../backend/src/main/java/com/citelens/analysisjob/domain/AnalysisJob.java) (`73줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `domain`
- **요구사항:** `FR-502`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-001`](CL-JOB-DOM-001.md) — 비동기 저자 관점 분석 작업 상태 열거형(DLQ 포함) (`analysisjob/domain`, `declared`)
- [`CL-JOB-DOM-002`](CL-JOB-DOM-002.md) — 저자 관점 분석 대상 모드(FULL_TEXT, ABSTRACT_FALLBACK) 열거형 (`analysisjob/domain`, `declared`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-AIN-001`](CL-JOB-AIN-001.md) — AnalysisJobResponse OpenAPI 1:1 매핑 응답 DTO (`analysisjob/adapter-in`)
- [`CL-JOB-AOU-001`](CL-JOB-AOU-001.md) — analysis_jobs·outbox_events 원자 등록·SKIP LOCKED·Lease 회수·Fencing 어댑터 (`analysisjob/adapter-out`)
- [`CL-JOB-APP-001`](CL-JOB-APP-001.md) — 동료심사 검증·Short-Lock·DB Unique·Transactional Outbox 원자 등록 핸들러 (`analysisjob/application`)
- [`CL-JOB-APP-002`](CL-JOB-APP-002.md) — 비동기 분석 작업 상태 단건 조회 핸들러 (`analysisjob/application`)
- [`CL-JOB-APP-003`](CL-JOB-APP-003.md) — Lease 회수·SKIP LOCKED 소비·트랜잭션 외 본문 분석 실행·Fencing 확정 핸들러 (`analysisjob/application`)
- [`CL-JOB-PIN-001`](CL-JOB-PIN-001.md) — 저자 관점 비동기 분석 작업 멱등 등록(Outbox) 인바운드 포트 (`analysisjob/port-in`)
- [`CL-JOB-PIN-002`](CL-JOB-PIN-002.md) — 비동기 분석 작업 상태 단건 조회 인바운드 포트 (`analysisjob/port-in`)
- [`CL-JOB-POU-001`](CL-JOB-POU-001.md) — analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트 (`analysisjob/port-out`)
- [`CL-LNS-AIN-002`](../lens/CL-LNS-AIN-002.md) — AnalysisJobResponse OpenAPI 1:1 매핑 응답 DTO (`lens/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/analysisjob/domain/AnalysisJobDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/analysisjob/domain/AnalysisJobDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
