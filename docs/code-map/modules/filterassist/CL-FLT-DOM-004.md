---
id: CL-FLT-DOM-004
feature: filterassist
layer: domain
file: backend/src/main/java/com/citelens/filterassist/domain/RelaxationEvent.java
reqs: [FR-203]
pattern: ValueObject
---

# CL-FLT-DOM-004 — RelaxationEvent

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 과소 결과 자동 완화 중 어떤 단계에서 어떤 조건을 왜 변경했는지 기록하는 단일 이벤트를 불변으로 표현한다.
- **비책임 (Does NOT Own):** 완화 단계 실행 흐름 제어는 `AutoRelaxationEngine`에 위임한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `record RelaxationEvent(int step, String field, String before, String after, String reason)`
- **불변식 (Invariants):** `step`은 `1..3`, 문자열 필드는 비어 있지 않아야 한다.
- **실패 / 예외 정책:** 불변식 위반 시 `IllegalArgumentException`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ValueObject `record`
- **선택 이유:** 사용자에게 자동 완화 사유를 투명하게 설명하고 단위 테스트에서 단계별 순서를 정확히 단언한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `AutoRelaxationEngine`이 생성하고 `FilterAssistResponseDto`가 OpenAPI `RelaxationEvent`로 직렬화한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `step` 범위 변경 시 `openapi.yaml` `minimum/maximum` 제약을 함께 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-203`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-DOM-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/domain/RelaxationEvent.java`](../../../../backend/src/main/java/com/citelens/filterassist/domain/RelaxationEvent.java) (`37줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `domain`
- **요구사항:** `FR-203`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AIN-001`](CL-FLT-AIN-001.md) — FilterAssistPreviewResponse OpenAPI 1:1 매핑 응답 DTO 및 명시적 Mapper (`filterassist/adapter-in`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`)
- [`CL-FLT-DOM-008`](CL-FLT-DOM-008.md) — 과소 결과(2건 미만) 방지 3단계 조건 자동 완화 상태 머신(철회 제외 불변) (`filterassist/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
