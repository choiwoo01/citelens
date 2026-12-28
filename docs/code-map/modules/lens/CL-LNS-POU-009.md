---
id: CL-LNS-POU-009
feature: lens
layer: port-out
file: backend/src/main/java/com/citelens/lens/application/port/out/LensSingleFlightLockPort.java
reqs: [FR-403, FR-404, NFR-03]
pattern: OutboundPort
---

# CL-LNS-POU-009 — Diff Lens·저자 궤적 분산 Single-Flight 락 포트

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 동일 비교 해시/저자 궤적 캐시 미스 시 동시 LLM 중복 호출을 완화하는 짧은 UUID 토큰 락 계약을 정의한다.
- **비책임 (Does NOT Own):** Redis 통신·Lua 스크립트 세부사항(`RedisLensSingleFlightLockAdapter` 담당).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `Optional<String> tryAcquire(String lockKey, Duration ttl)`, `void release(String lockKey, String ownerToken)`
- **불변식:** 해제 시 반드시 획득 당시 반환된 소유자 토큰을 전달한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** OutboundPort
- **선택 이유:** `analysisjob` 내부 `port.out`에 의존하지 않고 `lens` Bounded Context 독립성을 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `ComparePaperLensesHandler`, `GenerateAuthorTrajectoryHandler`가 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 고정 상수 토큰을 반환하거나 무조건 `DEL`하는 구현을 금지한다(`runtime-safety-and-resilience.md` §3).

## 6. 변경 이력 (Change Log)
- `2026-12-28`: CP1 적대적 감사 `F-08`, `F-13` 조치로 신규 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-POU-009`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/application/port/out/LensSingleFlightLockPort.java`](../../../../backend/src/main/java/com/citelens/lens/application/port/out/LensSingleFlightLockPort.java) (`27줄`, `java`)
- **Bounded Context / Layer:** `lens` / `port-out`
- **요구사항:** `FR-403`, `FR-404`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-AOU-009`](CL-LNS-AOU-009.md) — UUID 소유자 토큰 + Lua 원자 해제 기반 Redis Single-Flight 락 어댑터 (`lens/adapter-out`)
- [`CL-LNS-APP-004`](CL-LNS-APP-004.md) — 0-LLM 5축 비교 매트릭스·422 사전 검증·Single-Flight 종합 캐시·Outbox 큐잉 핸들러 (`lens/application`)
- [`CL-LNS-APP-007`](CL-LNS-APP-007.md) — 저자 대표 분석 논문(2~6편) 기반 관점 진화 궤적 Single-Flight 생성·지문 캐시·검증 핸들러 (`lens/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/LensDistributedGuardsIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/lens/LensDistributedGuardsIntegrationTest.java)
<!-- AUTO-INDEX:END -->
