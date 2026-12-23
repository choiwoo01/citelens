---
id: CL-FLT-PIN-001
feature: filterassist
layer: port-in
file: backend/src/main/java/com/citelens/filterassist/application/port/in/PreviewFilterPresetsUseCase.java
reqs: [FR-201, FR-202, FR-203]
pattern: InboundPort
---

# CL-FLT-PIN-001 — PreviewFilterPresetsUseCase

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 자연어 질문 기반 3종 필터 프리셋 추천·Dry-Run·자동 완화 유스케이스 진입 계약(`Command`, `preview`).
- **비책임 (Does NOT Own):** HTTP 매핑 및 내부 오케스트레이션 구현은 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `FilterAssistPreview preview(Command command)`
- **불변식 (Invariants):** `Command(question, domainProfile, peerReviewedOnly)`.
- **실패 / 예외 정책:** 입력 검증 실패 시 `DomainException(INVALID_REQUEST)`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** InboundPort (Hexagonal)
- **선택 이유:** 컨트롤러가 구체 핸들러 대신 포트 인터페이스에만 의존하도록 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `FilterAssistController`가 호출하고 `PreviewFilterPresetsHandler`가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 시그니처 변경 시 `FilterAssistController`와 `PreviewFilterPresetsHandler`를 함께 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `FR-203`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-PIN-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/application/port/in/PreviewFilterPresetsUseCase.java`](../../../../backend/src/main/java/com/citelens/filterassist/application/port/in/PreviewFilterPresetsUseCase.java) (`20줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `port-in`
- **요구사항:** `FR-201`, `FR-202`, `FR-203`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AIN-002`](CL-FLT-AIN-002.md) — 자연어 필터 프리셋 추천 및 Dry-Run 미리보기 REST 컨트롤러 (`filterassist/adapter-in`)
- [`CL-FLT-APP-001`](CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
