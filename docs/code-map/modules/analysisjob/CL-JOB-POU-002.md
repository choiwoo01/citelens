---
id: CL-JOB-POU-002
feature: analysisjob
layer: port-out
file: backend/src/main/java/com/citelens/analysisjob/application/port/out/JobShortLockPort.java
reqs: [FR-502, NFR-03]
pattern: LockPort
---

# CL-JOB-POU-002 — JobShortLockPort

## 1. 책임과 비책임 경계
- **책임:** 등록 시점 짧은 선점 락(`Short-Lock`) 인터페이스.
- **비책임:** LLM/GROBID 호출 구간 전체 락 유지 금지(`ADR-004`).

## 2. 공개 계약 및 불변식
- `tryAcquire(key, ttl) -> Optional<String>`, `release(key, ownerToken) -> boolean`.

## 3. 적용 OOP 패턴 및 선택 근거
- LockPort로 Redis 장애 시 DB Unique 폴백 전환을 단순화.

## 4. 연관 컴포넌트 상호작용
- `RedisJobShortLockAdapter`가 구현.

## 5. 수정 시 에이전트 주의사항
- 긴 TTL(10초+)을 넘기지 않는다.

## 6. 변경 이력
- `2026-12-26`: UUID 소유자 토큰 반환 및 소유자 검증 해제 시그니처로 변경
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-POU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/application/port/out/JobShortLockPort.java`](../../../../backend/src/main/java/com/citelens/analysisjob/application/port/out/JobShortLockPort.java) (`20줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `port-out`
- **요구사항:** `FR-502`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-JOB-AOU-002`](CL-JOB-AOU-002.md) — Redis SET NX EX 기반 짧은 등록 선점 락(장애 시 DB Unique 폴백) (`analysisjob/adapter-out`)
- [`CL-JOB-APP-001`](CL-JOB-APP-001.md) — 동료심사 검증·Short-Lock·DB Unique·Transactional Outbox 원자 등록 핸들러 (`analysisjob/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java)
<!-- AUTO-INDEX:END -->
