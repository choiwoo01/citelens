---
id: CL-LNS-AOU-010
feature: lens
layer: adapter-out
file: backend/src/main/java/com/citelens/lens/adapter/out/cache/RedisGeminiBudgetGuardAdapter.java
reqs: [FR-403, FR-404, NFR-03]
pattern: DistributedBudgetGuard
---

# CL-LNS-AOU-010 — Redis Lua 원자 월간 Gemini 예산 가드 어댑터

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `citelens:budget:gemini:{yyyyMM}` 키 기반 월간 하드캡 원자 예약(`INCRBY` + `EXPIRE 40d`) 및 Redis 장애 시 인메모리 폴백.
- **비책임 (Does NOT Own):** OpenAlex 일일 예산(`RedisDailyBudgetGuardAdapter` 담당).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `void reserveMicroUsd(long costMicroUsd)`
- **불변식:** `current + cost > hardCap`이면 Redis 키를 증가시키지 않고 `-1`을 반환해 `503 EXTERNAL_BUDGET_EXCEEDED`로 차단한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** DistributedBudgetGuard
- **선택 이유:** 다중 레플리카 환경에서 JVM 메모리 카운터 대신 Redis Lua 스크립트를 주 저장소로 사용해 하드캡 우회를 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CiteLensRuntimeProperties.llm().gemini().monthlyBudgetHardCapUsd()`와 UTC `Clock`을 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Redis 단절 폴백 시에도 하드캡 초과 시 차단 불변식을 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: CP1 적대적 감사 `F-11` 조치로 신규 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-AOU-010`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/adapter/out/cache/RedisGeminiBudgetGuardAdapter.java`](../../../../backend/src/main/java/com/citelens/lens/adapter/out/cache/RedisGeminiBudgetGuardAdapter.java) (`107줄`, `java`)
- **Bounded Context / Layer:** `lens` / `adapter-out`
- **요구사항:** `FR-403`, `FR-404`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-POU-010`](CL-LNS-POU-010.md) — Gemini 월간 LLM 비용 예산(마이크로달러) 분산 원자 차감·하드캡 차단 포트 (`lens/port-out`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/LensDistributedGuardsIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/lens/LensDistributedGuardsIntegrationTest.java)
<!-- AUTO-INDEX:END -->
