---
id: CL-JOB-APP-002
feature: analysisjob
layer: application
file: backend/src/main/java/com/citelens/analysisjob/application/service/GetAnalysisJobStatusHandler.java
reqs: [FR-502]
pattern: UseCaseHandler
---

# CL-JOB-APP-002 — GetAnalysisJobStatusHandler

## 1. 책임과 비책임 경계
- **책임:** `jobId` 단건 작업 상태 조회 유스케이스 핸들러.
- **비책임:** 작업 생성 및 재시도.

## 2. 공개 계약 및 불변식
- 단일 공개 메서드 `getStatus(UUID)`. 미존재 시 `JOB_NOT_FOUND`(404).

## 3. 적용 OOP 패턴 및 선택 근거
- `1-UseCase-1-Handler`.

## 4. 연관 컴포넌트 상호작용
- `AnalysisJobRepositoryPort` 사용.

## 5. 수정 시 에이전트 주의사항
- 없음.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-APP-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/application/service/GetAnalysisJobStatusHandler.java`](../../../../backend/src/main/java/com/citelens/analysisjob/application/service/GetAnalysisJobStatusHandler.java) (`34줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `application`
- **요구사항:** `FR-502`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-003`](CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-PIN-002`](CL-JOB-PIN-002.md) — 비동기 분석 작업 상태 단건 조회 인바운드 포트 (`analysisjob/port-in`, `code_import`)
- [`CL-JOB-POU-001`](CL-JOB-POU-001.md) — analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트 (`analysisjob/port-out`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
