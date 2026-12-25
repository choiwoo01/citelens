---
id: CL-FLT-AOU-003
feature: filterassist
layer: adapter-out
file: backend/src/main/java/com/citelens/filterassist/adapter/out/cache/RedisFilterAssistCacheAdapter.java
reqs: [FR-201, FR-202, NFR-01, NFR-05]
pattern: RedisCacheAdapter
---

# CL-FLT-AOU-003 — RedisFilterAssistCacheAdapter

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 질문 프리셋(30m TTL), Dry-Run 결과(5m TTL), 스탬피드 락(`SET NX EX 3s`)을 Redis에 저장·조회한다.
- **비책임 (Does NOT Own):** SHA-256 정규화 키 계산은 `NormalizedFilterHash`가 소유한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `FilterAssistCachePort` 전 메서드 구현
- **불변식 (Invariants):** 모든 Redis 예외는 경고 로그 후 soft-fail로 우회하며, 스탬피드 락은 UUID 토큰을 저장하고 Lua(`GET == ARGV[1]` → `DEL`)로 본인 토큰일 때만 삭제한다.
- **실패 / 예외 정책:** Redis 장애 시 캐시 미스 또는 락 미획득(`Optional.empty()`) 반환, 소유자 불일치 해제 시 `false` 반환.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** RedisCacheAdapter (Graceful Degradation)
- **선택 이유:** 캐시 장애가 검색·미리보기 API 전체 장애로 전이되는 것을 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PreviewFilterPresetsHandler`가 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `FilterPresetAst` / `DryRunMetrics` 필드 변경 시 기존 캐시 TTL 만료 또는 키 버전업 필요.

## 6. 변경 이력 (Change Log)
- `2026-12-26`: 고정 `"1"`/`delete()` 제거, UUID 토큰 + Lua 원자 소유자 검증 해제 적용 (`FR-202`, `NFR-05`)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `NFR-01`, `NFR-05`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-AOU-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/adapter/out/cache/RedisFilterAssistCacheAdapter.java`](../../../../backend/src/main/java/com/citelens/filterassist/adapter/out/cache/RedisFilterAssistCacheAdapter.java) (`130줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `adapter-out`
- **요구사항:** `FR-201`, `FR-202`, `NFR-01`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`, `code_import`)
- [`CL-FLT-POU-003`](CL-FLT-POU-003.md) — 정규화 질문·Dry-Run 해시 캐시 및 스탬피드 방지 락 포트 (`filterassist/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
