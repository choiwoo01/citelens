---
id: CL-JOB-PIN-002
feature: analysisjob
layer: port-in
file: backend/src/main/java/com/citelens/analysisjob/application/port/in/GetAnalysisJobStatusUseCase.java
reqs: [FR-502]
pattern: InboundPort
---

# CL-JOB-PIN-002 — GetAnalysisJobStatusUseCase

## 1. 책임과 비책임 경계
- **책임:** `jobId` 기반 작업 상태 조회 인바운드 포트.
- **비책임:** HTTP 직렬화.

## 2. 공개 계약 및 불변식
- 미존재 시 `DomainException(JOB_NOT_FOUND)`.

## 3. 적용 OOP 패턴 및 선택 근거
- InboundPort (Hexagonal).

## 4. 연관 컴포넌트 상호작용
- `AnalysisJobController`가 호출하고 `GetAnalysisJobStatusHandler`가 구현.

## 5. 수정 시 에이전트 주의사항
- 없음.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-PIN-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/application/port/in/GetAnalysisJobStatusUseCase.java`](../../../../backend/src/main/java/com/citelens/analysisjob/application/port/in/GetAnalysisJobStatusUseCase.java) (`18줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `port-in`
- **요구사항:** `FR-502`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-003`](CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-AIN-002`](CL-JOB-AIN-002.md) — 비동기 분석 작업 진행 상태 단건 조회 REST 컨트롤러 (`analysisjob/adapter-in`)
- [`CL-JOB-APP-002`](CL-JOB-APP-002.md) — 비동기 분석 작업 상태 단건 조회 핸들러 (`analysisjob/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
