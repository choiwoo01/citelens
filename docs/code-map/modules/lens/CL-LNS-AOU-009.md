---
id: CL-LNS-AOU-009
feature: lens
layer: adapter-out
file: backend/src/main/java/com/citelens/lens/adapter/out/cache/RedisLensSingleFlightLockAdapter.java
reqs: [FR-403, FR-404, NFR-03]
pattern: DistributedLockAdapter
---

# CL-LNS-AOU-009 — Redis UUID 토큰 + Lua 원자 해제 Single-Flight 락 어댑터

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Redis `SET NX EX` UUID 소유자 토큰 저장 및 Lua `GET == ARGV[1] DEL` 원자 해제.
- **비책임 (Does NOT Own):** DB 캐시 읽기/쓰기 및 LLM 호출.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `tryAcquire`, `release`
- **불변식:** Redis 장애 시 `Optional.empty()`를 반환해 핵심 조회/생성 흐름을 중단시키지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** DistributedLockAdapter
- **선택 이유:** 타 워커가 재획득한 락을 만료 직후 삭제하는 레이스 결함을 원자 스크립트로 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `LensSingleFlightLockPort` 구현체로 `ComparePaperLensesHandler`와 `GenerateAuthorTrajectoryHandler`에 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `redisTemplate.delete(...)` 직접 호출을 절대 사용하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: CP1 적대적 감사 `F-08`, `F-13` 조치로 신규 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-AOU-009`
- **소스 파일:** [`backend/src/main/java/com/citelens/lens/adapter/out/cache/RedisLensSingleFlightLockAdapter.java`](../../../../backend/src/main/java/com/citelens/lens/adapter/out/cache/RedisLensSingleFlightLockAdapter.java) (`60줄`, `java`)
- **Bounded Context / Layer:** `lens` / `adapter-out`
- **요구사항:** `FR-403`, `FR-404`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-POU-009`](CL-LNS-POU-009.md) — Diff Lens·저자 궤적 캐시 스탬피드 방지용 UUID 토큰 기반 분산 Single-Flight 락 포트 (`lens/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/lens/LensDistributedGuardsIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/lens/LensDistributedGuardsIntegrationTest.java)
<!-- AUTO-INDEX:END -->
