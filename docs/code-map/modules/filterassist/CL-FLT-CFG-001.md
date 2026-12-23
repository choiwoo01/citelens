---
id: CL-FLT-CFG-001
feature: filterassist
layer: config
file: backend/src/main/java/com/citelens/filterassist/config/FilterAssistConfig.java
reqs: [FR-201, FR-203]
pattern: BeanConfig
---

# CL-FLT-CFG-001 — FilterAssistConfig

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 순수 Java 도메인 정책(`RuleBasedPresetFallback`, `AutoRelaxationEngine`)을 스프링 빈으로 조립한다.
- **비책임 (Does NOT Own):** 도메인 규칙 구현 및 외부 어댑터 로직.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `@Bean ruleBasedPresetFallback()`, `@Bean autoRelaxationEngine()`
- **불변식 (Invariants):** 상태 없는 싱글톤 빈.
- **실패 / 예외 정책:** 없음.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** BeanConfig (Composition Root)
- **선택 이유:** `domain/` 패키지가 Spring 어노테이션에 오염되지 않도록 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PreviewFilterPresetsHandler`에 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 도메인 클래스에 `@Component`를 붙이지 않고 이곳에서만 조립한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-203`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-CFG-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/config/FilterAssistConfig.java`](../../../../backend/src/main/java/com/citelens/filterassist/config/FilterAssistConfig.java) (`29줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `config`
- **요구사항:** `FR-201`, `FR-203`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-007`](CL-FLT-DOM-007.md) — LLM 장애·429·타임아웃 시 결정론적 3종 프리셋 규칙 기반 폴백 생성기 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-008`](CL-FLT-DOM-008.md) — 과소 결과(2건 미만) 방지 3단계 조건 자동 완화 상태 머신(철회 제외 불변) (`filterassist/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
