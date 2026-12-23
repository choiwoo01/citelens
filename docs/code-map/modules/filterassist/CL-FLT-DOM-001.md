---
id: CL-FLT-DOM-001
feature: filterassist
layer: domain
file: backend/src/main/java/com/citelens/filterassist/domain/PresetType.java
reqs: [FR-201]
pattern: ValueEnum
---

# CL-FLT-DOM-001 — PresetType

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 자연어 질문에서 생성되는 3종 프리셋 역할(`FOUNDATIONAL_LINEAGE`, `RECENT_MOMENTUM`, `PRACTICAL_IMPLEMENTATION`) 열거형을 정의한다.
- **비책임 (Does NOT Own):** 프리셋별 실제 조건 생성 및 Dry-Run 실행은 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `enum PresetType`
- **불변식 (Invariants):** OpenAPI `PresetType` 및 프롬프트 JSON Schema `enum`과 1:1 일치한다.
- **실패 / 예외 정책:** 미정의 문자열 변환 시 `IllegalArgumentException`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ValueEnum
- **선택 이유:** 매직 스트링을 제거하고 3종 프리셋 중복 검사를 타입 안전하게 수행한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `FilterPresetAst`, `RuleBasedPresetFallback`, `GeminiFilterAssistAdapter`에서 공통 키로 사용된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 항목 변경 시 `filter-assist-v1.0.json`, `openapi.yaml`, `filterAssistTypes.ts`를 동시에 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-DOM-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/domain/PresetType.java`](../../../../backend/src/main/java/com/citelens/filterassist/domain/PresetType.java) (`17줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `domain`
- **요구사항:** `FR-201`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-001`](CL-FLT-AOU-001.md) — Gemini generateContent(flash-lite, thinkingLevel=minimal, CircuitBreaker) 프리셋 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`)
- [`CL-FLT-DOM-007`](CL-FLT-DOM-007.md) — LLM 장애·429·타임아웃 시 결정론적 3종 프리셋 규칙 기반 폴백 생성기 (`filterassist/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java)
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
