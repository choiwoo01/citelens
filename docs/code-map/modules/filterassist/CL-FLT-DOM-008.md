---
id: CL-FLT-DOM-008
feature: filterassist
layer: domain
file: backend/src/main/java/com/citelens/filterassist/domain/AutoRelaxationEngine.java
reqs: [FR-203, NFR-04]
pattern: DomainPolicy
---

# CL-FLT-DOM-008 — AutoRelaxationEngine

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 초기 Dry-Run 결과가 2건 미만일 때 `hasCode` → `minCitations+venueTiers` → `yearRange+categories(+keywords)` 순으로 최대 3단계 자동 완화를 수행한다.
- **비책임 (Does NOT Own):** 철회 논문 제외 정책 완화 및 DB 조회 실행은 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `evaluateWithRelaxation(FilterPresetAst, Function<FilterPresetAst, DryRunMetrics>)`
- **불변식 (Invariants):** 결과가 2건 이상이 되는 즉시 추가 완화를 중단한다. 어떤 단계에서도 `RETRACTED` 제외 조건을 해제하지 않는다.
- **실패 / 예외 정책:** 모든 단계 후에도 2건 미만이면 `fallbackBroadened=true`로 최종 결과를 반환한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** DomainPolicy (함수 주입 기반 상태 머신)
- **선택 이유:** DB/Redis 의존 없이 순수 단위 테스트로 모든 완화 분기를 결정론적으로 검증할 수 있다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PreviewFilterPresetsHandler`가 캐시 감싼 Dry-Run evaluator를 주입해 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 완화 단계 추가 시 `RelaxationEvent.step` 제약(`1..3`)과 충돌하지 않게 설계한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-203`, `NFR-04`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-DOM-008`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/domain/AutoRelaxationEngine.java`](../../../../backend/src/main/java/com/citelens/filterassist/domain/AutoRelaxationEngine.java) (`103줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `domain`
- **요구사항:** `FR-203`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `declared`)
- [`CL-FLT-DOM-004`](CL-FLT-DOM-004.md) — 과소 결과 자동 완화 이력 단일 단계 이벤트 불변 record (`filterassist/domain`, `declared`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`, `declared`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-APP-001`](CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)
- [`CL-FLT-CFG-001`](CL-FLT-CFG-001.md) — filterassist 도메인 정책(규칙 폴백, 자동 완화 엔진) 스프링 빈 조립 (`filterassist/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
