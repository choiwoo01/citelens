---
id: CL-JOB-APP-003
feature: analysisjob
layer: application
file: backend/src/main/java/com/citelens/analysisjob/application/service/ProcessOutboxBatchHandler.java
reqs: [FR-502, NFR-03, NFR-05]
pattern: UseCaseHandler
---

# CL-JOB-APP-003 — ProcessOutboxBatchHandler

## 1. 책임과 비책임 경계
- **책임:** 만료 Lease 회수 → `SKIP LOCKED` Outbox 배치 소비 → 짧은 DB Lease 선점 → 트랜잭션 외부에서 `RunFullTextLensUseCase` 실행 → Fencing 완료/재시도/DLQ 확정.
- **비책임:** `@Transactional`로 외부 I/O 구간 감싸기 금지.

## 2. 공개 계약 및 불변식
- 단일 공개 메서드 `processNextBatch(int)`. 배치 상한 `1..50`.

## 3. 적용 OOP 패턴 및 선택 근거
- `1-UseCase-1-Handler` + Cross-Feature `port-in` 호출.

## 4. 연관 컴포넌트 상호작용
- `RunFullTextLensUseCase`(`CL-LNS-PIN-003`), `AnalysisJobRepositoryPort` 사용.

## 5. 수정 시 에이전트 주의사항
- 이 클래스에 `@Transactional`을 추가하면 LLM 대기 시간 동안 커넥션 풀이 고갈된다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-APP-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/application/service/ProcessOutboxBatchHandler.java`](../../../../backend/src/main/java/com/citelens/analysisjob/application/service/ProcessOutboxBatchHandler.java) (`110줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `application`
- **요구사항:** `FR-502`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-001`](CL-JOB-DOM-001.md) — 비동기 저자 관점 분석 작업 상태 열거형(DLQ 포함) (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-003`](CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-004`](CL-JOB-DOM-004.md) — Transactional Outbox 이벤트 불변 record (`analysisjob/domain`, `code_import`)
- [`CL-JOB-PIN-003`](CL-JOB-PIN-003.md) — Outbox SKIP LOCKED 배치 소비 및 Lease 만료 회수 인바운드 포트 (`analysisjob/port-in`, `code_import`)
- [`CL-JOB-POU-001`](CL-JOB-POU-001.md) — analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트 (`analysisjob/port-out`, `code_import`)
- [`CL-LNS-PIN-003`](../lens/CL-LNS-PIN-003.md) — 본문 파싱·원문 근거 검증(>=0.90)·1회 축 재시도 기반 저자 관점 실행 포트 (`lens/port-in`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
