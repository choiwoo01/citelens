---
id: CL-FEAT-LAYER-001
feature: <feature>
layer: <layer>
file: <backend/src/main/java/... or frontend/src/... or backend/src/main/resources/db/migration/...>
reqs: [FR-xxx, NFR-xx]
pattern: <PatternName>
---

# CL-FEAT-LAYER-001 — 컴포넌트 제목

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 이 컴포넌트가 단일하게 책임지는 도메인 규칙 또는 어댑터 역할
- **비책임 (Does NOT Own):** 의도적으로 제외하고 다른 컴포넌트에 위임한 역할

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:**
- **불변식 (Invariants):** 생성자·도메인 메서드·스키마에서 항상 참이어야 하는 조건
- **실패 / 예외 정책:** 반환 타입(`sealed interface` 결과) 또는 예외 타입

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** (예: Value Object `record`, Strategy, 1-UseCase-1-Handler, ACL 등)
- **선택 이유:** 에이전트의 부분 수정 안전성, 테스트 결정론, 결합도 감소 측면의 근거

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 상위 호출자·하위 의존성·크로스스택(API/DB) 계약과 데이터를 주고받는 방식 요약

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 시 함께 확인해야 할 불변식, 성능 SLO(`NFR-xx`), 동시성/트랜잭션 경계, 부작용 주의점

## 6. 변경 이력 (Change Log)
- `YYYY-MM-DD`: 최초 작성 (`FR-xxx`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.
<!-- AUTO-INDEX:END -->
