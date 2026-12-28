---
id: CL-LNS-POU-010
feature: lens
layer: port-out
file: backend/src/main/java/com/citelens/lens/application/port/out/GeminiMonthlyBudgetGuardPort.java
reqs: [FR-403, FR-404, NFR-03]
pattern: OutboundPort
---

# CL-LNS-POU-010 — Gemini 월간 LLM 예산 하드캡 가드 포트

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Diff Lens 및 저자 궤적 Gemini 호출 전 월간 비용(마이크로달러) 원자 예약·하드캡 차단 계약 정의.
- **비책임 (Does NOT Own):** Redis 저장 및 로컬 폴백 구현(`RedisGeminiBudgetGuardAdapter` 담당).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `void reserveMicroUsd(long costMicroUsd)`
- **실패 정책:** 월간 하드캡 초과 시 `DomainException(ErrorCode.EXTERNAL_BUDGET_EXCEEDED)`(`503`) 발생.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** OutboundPort
- **선택 이유:** 외부 LLM 어댑터와 분산 비용 상태 저장소를 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `GeminiDiffSynthesisAdapter`, `GeminiAuthorTrajectoryAdapter`가 호출 직전에 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `Stage 6` 전역 LLM 예산 통합 시 단일 구현으로 승격 가능하도록 인터페이스를 최소화해 둔다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: CP1 적대적 감사 `F-11` 조치로 신규 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-POU-010`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/port/out/GeminiMonthlyBudgetGuardPort.java`](../../../../backend/src/main/java/com/citelens/lens/application/port/out/GeminiMonthlyBudgetGuardPort.java) (`15줄`, `java`)
- **Bounded Context / Layer:** `lens` / `port-out`
- **요구사항:** `FR-403`, `FR-404`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AOU-006`](CL-LNS-AOU-006.md) — Gemini 기반 Diff Lens 종합 어댑터(월간 예산 가드·응답 1MB 상한·CircuitBreaker) (`lens/adapter-out`)
- [`CL-LNS-AOU-008`](CL-LNS-AOU-008.md) — Gemini 저자 관점 진화 궤적 어댑터(월간 예산 가드·10K자 상한·응답 1MB 상한·CircuitBreaker) (`lens/adapter-out`)
- [`CL-LNS-AOU-010`](CL-LNS-AOU-010.md) — Redis Lua 원자 월간 Gemini 예산 가드(citelens:budget:gemini:{yyyyMM}, 장애 시 인메모리 폴백) (`lens/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
