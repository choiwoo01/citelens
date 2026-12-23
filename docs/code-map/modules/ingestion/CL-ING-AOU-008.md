---
id: CL-ING-AOU-008
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/cache/RedisLuaRateLimiterAdapter.java
reqs: [FR-501, NFR-03, NFR-05]
pattern: RedisLuaRateLimiter
---

# CL-ING-AOU-008 — `RedisLuaRateLimiterAdapter`

## 1. 책임과 비책임 경계
- **책임:** Redis 7 원자적 Lua 토큰 버킷 스크립트로 다중 인스턴스/스레드 환경에서 외부 API `429`를 원천 차단한다.
- **비책임:** 개별 API 호출 재시도 및 회로 차단(`DblpEnrichmentAdapter` 등 담당).

## 2. 공개 계약 및 불변식
- 키 `citelens:rl:{sourceKey}`(TTL `120s`), Redis 장애 시 보수적 인메모리 절반 속도(`2 * refillIntervalMs`)로 자동 강등.

## 3. 적용 OOP 패턴 및 선택 근거
- Lua 단일 실행으로 조회-차감 경합(Race Condition)을 제거한다.

## 4. 연관 컴포넌트 상호작용
- `CL-ING-POU-004` 구현체. `RateLimiterAndDblpIntegrationTest`에서 12스레드 버스트 테스트로 실증.

## 5. 수정 시 에이전트 주의사항
- Redis 장애 시 예외를 던져 수집을 전면 마비시키지 않고 절반 속도 폴백을 유지한다.

## 6. 변경 이력
- `2026-12-23`: Stage B (`FR-501`) 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-008`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/cache/RedisLuaRateLimiterAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/cache/RedisLuaRateLimiterAdapter.java) (`124줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-501`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-POU-004`](CL-ING-POU-004.md) — 외부 학술 API 중앙 토큰 버킷 Rate Limiter 포트 (`ingestion/port-out`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
