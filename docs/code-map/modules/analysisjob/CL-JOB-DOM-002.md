---
id: CL-JOB-DOM-002
feature: analysisjob
layer: domain
file: backend/src/main/java/com/citelens/analysisjob/domain/TargetMode.java
reqs: [FR-502]
pattern: ValueEnum
---

# CL-JOB-DOM-002 — TargetMode

## 1. 책임과 비책임 경계
- **책임:** 저자 관점 분석 대상 모드(`FULL_TEXT`, `ABSTRACT_FALLBACK`) 열거형 정의.
- **비책임:** 모드별 파서 선택.

## 2. 공개 계약 및 불변식
- `V4` `target_mode` CHECK 제약과 1:1 일치.

## 3. 적용 OOP 패턴 및 선택 근거
- ValueEnum.

## 4. 연관 컴포넌트 상호작용
- `AnalysisJob`, `PaperLensController`, `EnqueueLensAnalysisJobUseCase`에서 사용.

## 5. 수정 시 에이전트 주의사항
- `openapi.yaml`과 동기화.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-DOM-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/domain/TargetMode.java`](../../../../backend/src/main/java/com/citelens/analysisjob/domain/TargetMode.java) (`16줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `domain`
- **요구사항:** `FR-502`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-AOU-001`](CL-JOB-AOU-001.md) — analysis_jobs·outbox_events 원자 등록·SKIP LOCKED·Lease 회수·Fencing 어댑터 (`analysisjob/adapter-out`)
- [`CL-JOB-APP-001`](CL-JOB-APP-001.md) — 동료심사 검증·Short-Lock·DB Unique·Transactional Outbox 원자 등록 핸들러 (`analysisjob/application`)
- [`CL-JOB-DOM-003`](CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`)
- [`CL-JOB-PIN-001`](CL-JOB-PIN-001.md) — 저자 관점 비동기 분석 작업 멱등 등록(Outbox) 인바운드 포트 (`analysisjob/port-in`)
- [`CL-JOB-POU-001`](CL-JOB-POU-001.md) — analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트 (`analysisjob/port-out`)
- [`CL-LNS-AIN-003`](../lens/CL-LNS-AIN-003.md) — 저자 관점 5축 조회·본문 비동기 Outbox 등록(202)·초록 동기 분석(200) 컨트롤러 (`lens/adapter-in`)
- [`CL-LNS-APP-004`](../lens/CL-LNS-APP-004.md) — 0-LLM 5축 비교 매트릭스·422 사전 검증·Single-Flight 종합 캐시·Outbox 큐잉 핸들러 (`lens/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java)
- [`backend/src/test/java/com/citelens/analysisjob/domain/AnalysisJobDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/analysisjob/domain/AnalysisJobDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
