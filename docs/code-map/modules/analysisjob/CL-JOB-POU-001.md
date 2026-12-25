---
id: CL-JOB-POU-001
feature: analysisjob
layer: port-out
file: backend/src/main/java/com/citelens/analysisjob/application/port/out/AnalysisJobRepositoryPort.java
reqs: [FR-502, NFR-03, NFR-05]
pattern: OutboundPort
---

# CL-JOB-POU-001 — AnalysisJobRepositoryPort

## 1. 책임과 비책임 경계
- **책임:** 작업/Outbox 원자 등록, Lease 회수, `SKIP LOCKED` 선점, Fencing 완료/실패/DLQ 갱신 포트.
- **비책임:** 외부 LLM/파서 호출.

## 2. 공개 계약 및 불변식
- 모든 상태 확정은 `status='PROCESSING' AND locked_until > :now` Fencing 조건을 만족해야 반영된다.

## 3. 적용 OOP 패턴 및 선택 근거
- OutboundPort (Hexagonal).

## 4. 연관 컴포넌트 상호작용
- `JdbcAnalysisJobOutboxAdapter`가 구현.

## 5. 수정 시 에이전트 주의사항
- Fencing 조건 제거 시 이중 실행 경쟁 조건 발생.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-POU-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/application/port/out/AnalysisJobRepositoryPort.java`](../../../../backend/src/main/java/com/citelens/analysisjob/application/port/out/AnalysisJobRepositoryPort.java) (`47줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `port-out`
- **요구사항:** `FR-502`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-001`](CL-JOB-DOM-001.md) — 비동기 저자 관점 분석 작업 상태 열거형(DLQ 포함) (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-002`](CL-JOB-DOM-002.md) — 저자 관점 분석 대상 모드(FULL_TEXT, ABSTRACT_FALLBACK) 열거형 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-003`](CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-004`](CL-JOB-DOM-004.md) — Transactional Outbox 이벤트 불변 record (`analysisjob/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-AOU-001`](CL-JOB-AOU-001.md) — analysis_jobs·outbox_events 원자 등록·SKIP LOCKED·Lease 회수·Fencing 어댑터 (`analysisjob/adapter-out`)
- [`CL-JOB-APP-001`](CL-JOB-APP-001.md) — 동료심사 검증·Short-Lock·DB Unique·Transactional Outbox 원자 등록 핸들러 (`analysisjob/application`)
- [`CL-JOB-APP-002`](CL-JOB-APP-002.md) — 비동기 분석 작업 상태 단건 조회 핸들러 (`analysisjob/application`)
- [`CL-JOB-APP-003`](CL-JOB-APP-003.md) — Lease 회수·SKIP LOCKED 소비·트랜잭션 외 본문 분석 실행·Fencing 확정 핸들러 (`analysisjob/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java)
<!-- AUTO-INDEX:END -->
