---
id: CL-FLT-DOM-007
feature: filterassist
layer: domain
file: backend/src/main/java/com/citelens/filterassist/domain/RuleBasedPresetFallback.java
reqs: [FR-201, NFR-05]
pattern: DomainPolicy
---

# CL-FLT-DOM-007 — RuleBasedPresetFallback

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 외부 LLM API 장애(429, 타임아웃, 키 미설정, JSON 오류, 서킷 오픈) 시 한/영 키워드 매핑으로 결정론적 3종 프리셋을 생성한다.
- **비책임 (Does NOT Own):** LLM 호출 및 서킷 브레이커 상태 관리는 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `List<FilterPresetAst> generate(String question)`
- **불변식 (Invariants):** 항상 서로 다른 3종 `PresetType`을 반환하며, 모든 카테고리는 `ALLOWED_CATEGORIES` 내부 값만 사용한다.
- **실패 / 예외 정책:** 빈 질문도 기본 카테고리 3종 프리셋을 안전하게 반환한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** DomainPolicy (Strategy Fallback)
- **선택 이유:** 신뢰할 수 없는 외부 LLM 장애 시에도 서비스 연속성(99%+)을 보장한다(`NFR-05`).

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `FilterAssistConfig`에서 빈으로 등록되고 `PreviewFilterPresetsHandler`가 예외 폴백 시 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 폴백 결과는 질문 캐시에 저장하지 않아 LLM 복구 즉시 정상 응답으로 전환되도록 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `NFR-05`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-DOM-007`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/domain/RuleBasedPresetFallback.java`](../../../../backend/src/main/java/com/citelens/filterassist/domain/RuleBasedPresetFallback.java) (`117줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `domain`
- **요구사항:** `FR-201`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-001`](CL-FLT-DOM-001.md) — 자연어 필터 추천 3종 프리셋 유형 열거형 (`filterassist/domain`, `declared`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `declared`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-007`](../paper/CL-PPR-DOM-007.md) — 논문 검색 정렬 기준 열거형 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-APP-001`](CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)
- [`CL-FLT-CFG-001`](CL-FLT-CFG-001.md) — filterassist 도메인 정책(규칙 폴백, 자동 완화 엔진) 스프링 빈 조립 (`filterassist/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
