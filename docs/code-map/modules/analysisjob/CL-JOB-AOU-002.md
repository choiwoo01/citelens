---
id: CL-JOB-AOU-002
feature: analysisjob
layer: adapter-out
file: backend/src/main/java/com/citelens/analysisjob/adapter/out/cache/RedisJobShortLockAdapter.java
reqs: [FR-502, NFR-05]
pattern: RedisLockAdapter
---

# CL-JOB-AOU-002 — RedisJobShortLockAdapter

## 1. 책임과 비책임 경계
- **책임:** Redis `SET NX EX`에 UUID 소유자 토큰을 저장하고, Lua(`GET == ARGV[1]` → `DEL`)로 본인 토큰일 때만 해제하는 짧은 선점 락 제공(장애 시 soft-fail 우회).
- **비책임:** DB 정합성 보장(DB Unique가 최종 안전망).

## 2. 공개 계약 및 불변식
- 예외 발생 시 획득은 `Optional.empty()`, 해제는 `false` 반환으로 DB Unique 경로로 폴백.

## 3. 적용 OOP 패턴 및 선택 근거
- RedisLockAdapter (Graceful Degradation).

## 4. 연관 컴포넌트 상호작용
- `JobShortLockPort` 구현.

## 5. 수정 시 에이전트 주의사항
- 없음.

## 6. 변경 이력
- `2026-12-26`: 고정 `"1"`/`delete()` 제거, UUID 토큰 + Lua 원자 소유자 검증 해제 적용 (`FR-502`, `NFR-05`)
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-AOU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/adapter/out/cache/RedisJobShortLockAdapter.java`](../../../../backend/src/main/java/com/citelens/analysisjob/adapter/out/cache/RedisJobShortLockAdapter.java) (`68줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `adapter-out`
- **요구사항:** `FR-502`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-POU-002`](CL-JOB-POU-002.md) — 중복 분석 등록 완화용 짧은 Redis 선점 락(Short-Lock) 포트 (`analysisjob/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
