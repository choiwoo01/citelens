---
id: CL-FLT-POU-003
feature: filterassist
layer: port-out
file: backend/src/main/java/com/citelens/filterassist/application/port/out/FilterAssistCachePort.java
reqs: [FR-201, FR-202, NFR-01, NFR-05]
pattern: CachePort
---

# CL-FLT-POU-003 — FilterAssistCachePort

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 정규화 질문 프리셋 캐시, Dry-Run 해시 캐시, 스탬피드 방지 락 계약을 정의한다.
- **비책임 (Does NOT Own):** Redis 직렬화·TTL·장애 bypass 구현은 `RedisFilterAssistCacheAdapter`가 소유한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `get/putQuestionPresets`, `get/putDryRun`, `tryAcquireDryRunLock(dryRunHash) -> Optional<String>`, `releaseDryRunLock(dryRunHash, ownerToken) -> boolean`
- **불변식 (Invariants):** 캐시 장애 시 서비스 중단 없이 빈 Optional을 반환하며, 락 해제는 획득 시 발급된 UUID 소유자 토큰 일치 시에만 수행한다.
- **실패 / 예외 정책:** 예외를 던지지 않는 soft-fail 계약.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** CachePort (Hexagonal)
- **선택 이유:** 캐시 백엔드 교체 및 장애 격리 테스트를 용이하게 한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PreviewFilterPresetsHandler`가 호출하고 `RedisFilterAssistCacheAdapter`가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 락 획득 실패 시 무한 대기하지 않고 짧은 재조회 후 진행하도록 설계한다.

## 6. 변경 이력 (Change Log)
- `2026-12-26`: 스탬피드 락 시그니처를 UUID 소유자 토큰(`Optional<String>`) 및 `releaseDryRunLock(hash, ownerToken)`으로 변경
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `NFR-01`, `NFR-05`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-POU-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/application/port/out/FilterAssistCachePort.java`](../../../../backend/src/main/java/com/citelens/filterassist/application/port/out/FilterAssistCachePort.java) (`30줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `port-out`
- **요구사항:** `FR-201`, `FR-202`, `NFR-01`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-003`](CL-FLT-AOU-003.md) — 필터 추천 질문·Dry-Run 해시 Redis JSON 캐시 및 SET NX 스탬피드 락 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-APP-001`](CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java)
<!-- AUTO-INDEX:END -->
