---
id: CL-FLT-POU-001
feature: filterassist
layer: port-out
file: backend/src/main/java/com/citelens/filterassist/application/port/out/FilterPresetLlmPort.java
reqs: [FR-201, NFR-03]
pattern: OutboundPort
---

# CL-FLT-POU-001 — FilterPresetLlmPort

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 외부 LLM 공급자로부터 3종 `FilterPresetAst`를 생성하는 아웃바운드 계약을 정의한다.
- **비책임 (Does NOT Own):** HTTP 통신, 프롬프트 로딩, 서킷 브레이커는 `GeminiFilterAssistAdapter`가 소유한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `List<FilterPresetAst> generatePresets(String, DomainProfile, boolean)`
- **불변식 (Invariants):** 정상 반환 시 서로 다른 3종 `PresetType` 포함.
- **실패 / 예외 정책:** 장애/파싱 실패 시 `DomainException(EXTERNAL_LLM_ERROR)`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** OutboundPort (ACL)
- **선택 이유:** LLM 공급자 교체나 장애 주입 테스트(WireMock) 시 애플리케이션 계층 수정을 제거한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PreviewFilterPresetsHandler`가 호출하고 `GeminiFilterAssistAdapter`가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- API 키나 HTTP 헤더 타입을 포트 시그니처에 노출하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `NFR-03`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-POU-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/application/port/out/FilterPresetLlmPort.java`](../../../../backend/src/main/java/com/citelens/filterassist/application/port/out/FilterPresetLlmPort.java) (`19줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `port-out`
- **요구사항:** `FR-201`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-001`](CL-FLT-AOU-001.md) — Gemini generateContent(flash-lite, thinkingLevel=minimal, CircuitBreaker) 프리셋 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-APP-001`](CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
