---
id: CL-FLT-DOM-006
feature: filterassist
layer: domain
file: backend/src/main/java/com/citelens/filterassist/domain/NormalizedFilterHash.java
reqs: [FR-202, NFR-01]
pattern: ValueObject
---

# CL-FLT-DOM-006 — NormalizedFilterHash

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 질문 텍스트 및 필터 AST를 정규화·정렬해 순서 불변 SHA-256 캐시 키(64자 hex)를 생성한다.
- **비책임 (Does NOT Own):** Redis 키 접두어 및 TTL 정책은 `RedisFilterAssistCacheAdapter`에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `hashQuestion(...)`, `hashDryRun(...)`
- **불변식 (Invariants):** 키워드/카테고리/학회 등급 순서가 달라도 동일한 `hashDryRun` 해시를 반환한다.
- **실패 / 예외 정책:** SHA-256 알고리즘 부재 시 `IllegalStateException`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Pure Static Utility
- **선택 이유:** 순수 Java `MessageDigest`로 결정론적 캐시 히트율을 극대화하고 단위 테스트를 단순화한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PreviewFilterPresetsHandler`가 질문·Dry-Run Redis 캐시 조회/저장 키 계산에 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `rationale`이나 `presetType`은 `hashDryRun`에 포함하지 않는다(동일 조건 공유 캐시 보장).

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-202`, `NFR-01`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-DOM-006`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/domain/NormalizedFilterHash.java`](../../../../backend/src/main/java/com/citelens/filterassist/domain/NormalizedFilterHash.java) (`77줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `domain`
- **요구사항:** `FR-202`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `declared`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-APP-001`](CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
