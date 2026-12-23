---
id: CL-JOB-AIN-002
feature: analysisjob
layer: adapter-in
file: backend/src/main/java/com/citelens/analysisjob/adapter/in/web/AnalysisJobController.java
reqs: [FR-502]
pattern: RestController
---

# CL-JOB-AIN-002 — AnalysisJobController

## 1. 책임과 비책임 경계
- **책임:** `GET /api/v1/jobs/{jobId}` 진행 상태 조회.
- **비책임:** 작업 실행 및 트랜잭션.

## 2. 공개 계약 및 불변식
- UUID 경로 변수 바인딩, 미존재 시 `404 JOB_NOT_FOUND`.

## 3. 적용 OOP 패턴 및 선택 근거
- Thin RestController + `@citelens-endpoints` 크로스스택 자동 링크.

## 4. 연관 컴포넌트 상호작용
- `GetAnalysisJobStatusUseCase` 호출, 프론트엔드 `lensApi.ts`와 연결.

## 5. 수정 시 에이전트 주의사항
- `@Transactional` 추가 금지.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-AIN-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/adapter/in/web/AnalysisJobController.java`](../../../../backend/src/main/java/com/citelens/analysisjob/adapter/in/web/AnalysisJobController.java) (`34줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `adapter-in`
- **요구사항:** `FR-502`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-AIN-001`](CL-JOB-AIN-001.md) — AnalysisJobResponse OpenAPI 1:1 매핑 응답 DTO (`analysisjob/adapter-in`, `declared`)
- [`CL-JOB-PIN-002`](CL-JOB-PIN-002.md) — 비동기 분석 작업 상태 단건 조회 인바운드 포트 (`analysisjob/port-in`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-LNS-API-001`](../lens/CL-LNS-API-001.md) — 공유 엔드포인트 `GET /api/v1/jobs/{param}` (`lens/api`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
