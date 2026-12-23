---
id: CL-JOB-AIN-001
feature: analysisjob
layer: adapter-in
file: backend/src/main/java/com/citelens/analysisjob/adapter/in/web/JobStatusResponseDto.java
reqs: [FR-502]
pattern: ResponseDtoRecord
---

# CL-JOB-AIN-001 — JobStatusResponseDto

## 1. 책임과 비책임 경계
- **책임:** `AnalysisJob`을 `openapi.yaml` `AnalysisJobResponse` JSON과 1:1 매핑.
- **비책임:** 도메인 상태 전이.

## 2. 공개 계약 및 불변식
- `lastErrorDetail`(내부 예외 상세)은 응답에 노출하지 않고 `lastErrorCode`만 반환.

## 3. 적용 OOP 패턴 및 선택 근거
- ResponseDtoRecord + 명시적 Mapper.

## 4. 연관 컴포넌트 상호작용
- `AnalysisJobController`에서 반환.

## 5. 수정 시 에이전트 주의사항
- 민감 정보·스택트레이스 필드를 추가하지 않는다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-AIN-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/adapter/in/web/JobStatusResponseDto.java`](../../../../backend/src/main/java/com/citelens/analysisjob/adapter/in/web/JobStatusResponseDto.java) (`43줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `adapter-in`
- **요구사항:** `FR-502`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-003`](CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-AIN-002`](CL-JOB-AIN-002.md) — 비동기 분석 작업 진행 상태 단건 조회 REST 컨트롤러 (`analysisjob/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
