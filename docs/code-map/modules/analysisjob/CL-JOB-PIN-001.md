---
id: CL-JOB-PIN-001
feature: analysisjob
layer: port-in
file: backend/src/main/java/com/citelens/analysisjob/application/port/in/EnqueueLensAnalysisJobUseCase.java
reqs: [FR-502, NFR-03]
pattern: InboundPort
---

# CL-JOB-PIN-001 — EnqueueLensAnalysisJobUseCase

## 1. 책임과 비책임 경계
- **책임:** 비동기 분석 작업 멱등 등록 인바운드 포트.
- **비책임:** HTTP 상태코드 매핑(`200` vs `202`).

## 2. 공개 계약 및 불변식
- `EnqueueResult enqueue(Command)`: `alreadyCompleted`가 `true`이면 `200 OK`, 아니면 `202 Accepted`.

## 3. 적용 OOP 패턴 및 선택 근거
- `lens` 컨트롤러가 `analysisjob` 내부 구현 대신 공개 `port-in`만 참조하도록 캡슐화.

## 4. 연관 컴포넌트 상호작용
- `PaperLensController`가 호출하고 `EnqueueLensAnalysisJobHandler`가 구현.

## 5. 수정 시 에이전트 주의사항
- `Command` 필드 변경 시 호출자 동시 갱신.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-PIN-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/application/port/in/EnqueueLensAnalysisJobUseCase.java`](../../../../backend/src/main/java/com/citelens/analysisjob/application/port/in/EnqueueLensAnalysisJobUseCase.java) (`23줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `port-in`
- **요구사항:** `FR-502`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-002`](CL-JOB-DOM-002.md) — 저자 관점 분석 대상 모드(FULL_TEXT, ABSTRACT_FALLBACK) 열거형 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-003`](CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-APP-001`](CL-JOB-APP-001.md) — 동료심사 검증·Short-Lock·DB Unique·Transactional Outbox 원자 등록 핸들러 (`analysisjob/application`)
- [`CL-LNS-AIN-003`](../lens/CL-LNS-AIN-003.md) — 저자 관점 5축 조회·본문 비동기 Outbox 등록(202)·초록 동기 분석(200) 컨트롤러 (`lens/adapter-in`)
- [`CL-LNS-APP-004`](../lens/CL-LNS-APP-004.md) — 0-LLM 5축 비교 매트릭스·422 사전 검증·Single-Flight 종합 캐시·Outbox 큐잉 핸들러 (`lens/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
