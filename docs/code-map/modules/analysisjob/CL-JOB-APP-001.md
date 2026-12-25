---
id: CL-JOB-APP-001
feature: analysisjob
layer: application
file: backend/src/main/java/com/citelens/analysisjob/application/service/EnqueueLensAnalysisJobHandler.java
reqs: [FR-502, NFR-03]
pattern: UseCaseHandler
---

# CL-JOB-APP-001 — EnqueueLensAnalysisJobHandler

## 1. 책임과 비책임 경계
- **책임:** 동료심사 검증 → 5s Redis Short-Lock → 원자 등록(`analysis_jobs` + `outbox_events`) 오케스트레이션.
- **비책임:** 외부 LLM/파서 호출.

## 2. 공개 계약 및 불변식
- 단일 공개 메서드 `enqueue(Command)`. `RETRACTED`/`PREPRINT`는 `INVALID_REQUEST`로 즉시 차단.

## 3. 적용 OOP 패턴 및 선택 근거
- `1-UseCase-1-Handler` + Short-Lock(`ADR-004`).

## 4. 연관 컴포넌트 상호작용
- `AnalysisJobRepositoryPort`, `JobShortLockPort` 사용.

## 5. 수정 시 에이전트 주의사항
- 락 해제는 `finally`에서 `lockToken.ifPresent(token -> shortLockPort.release(lockKey, token))`으로 실행.

## 6. 변경 이력
- `2026-12-26`: Short-Lock 획득·해제를 `Optional<String>` 소유자 토큰 기반으로 변경
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-APP-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/application/service/EnqueueLensAnalysisJobHandler.java`](../../../../backend/src/main/java/com/citelens/analysisjob/application/service/EnqueueLensAnalysisJobHandler.java) (`81줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `application`
- **요구사항:** `FR-502`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-001`](CL-JOB-DOM-001.md) — 비동기 저자 관점 분석 작업 상태 열거형(DLQ 포함) (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-002`](CL-JOB-DOM-002.md) — 저자 관점 분석 대상 모드(FULL_TEXT, ABSTRACT_FALLBACK) 열거형 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-003`](CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-PIN-001`](CL-JOB-PIN-001.md) — 저자 관점 비동기 분석 작업 멱등 등록(Outbox) 인바운드 포트 (`analysisjob/port-in`, `code_import`)
- [`CL-JOB-POU-001`](CL-JOB-POU-001.md) — analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트 (`analysisjob/port-out`, `code_import`)
- [`CL-JOB-POU-002`](CL-JOB-POU-002.md) — 중복 분석 등록 완화용 짧은 Redis 선점 락(Short-Lock) 포트 (`analysisjob/port-out`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
