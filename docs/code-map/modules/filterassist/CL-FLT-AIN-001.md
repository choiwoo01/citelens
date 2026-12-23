---
id: CL-FLT-AIN-001
feature: filterassist
layer: adapter-in
file: backend/src/main/java/com/citelens/filterassist/adapter/in/web/FilterAssistResponseDto.java
reqs: [FR-201, FR-202, FR-203]
pattern: ResponseDtoRecord
---

# CL-FLT-AIN-001 — FilterAssistResponseDto

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `FilterAssistPreview` 도메인 결과를 `openapi.yaml` `FilterAssistPreviewResponse` JSON 계약과 1:1 매핑하는 불변 DTO 및 명시적 `from(...)` Mapper.
- **비책임 (Does NOT Own):** `paper.adapter.*` DTO 재사용(Feature 캡슐화 준수를 위해 내부 `PaperSummaryDto` 보유).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `FilterAssistResponseDto.from(FilterAssistPreview)`
- **불변식 (Invariants):** `openapi.yaml` 필수 필드와 완전 일치.
- **실패 / 예외 정책:** 없음.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ResponseDtoRecord + Explicit Mapper
- **선택 이유:** 타 Feature 어댑터 결합 없이 스키마 드리프트 0건을 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `FilterAssistController`가 반환하며 프론트엔드 `filterAssistTypes.ts`와 1:1 대응한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `PaperSummaryDto` 필드 변경 시 `openapi.yaml` `PaperSummary` 및 `paperTypes.ts`와 맞춘다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `FR-203`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-AIN-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/adapter/in/web/FilterAssistResponseDto.java`](../../../../backend/src/main/java/com/citelens/filterassist/adapter/in/web/FilterAssistResponseDto.java) (`119줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `adapter-in`
- **요구사항:** `FR-201`, `FR-202`, `FR-203`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-004`](CL-FLT-DOM-004.md) — 과소 결과 자동 완화 이력 단일 단계 이벤트 불변 record (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`, `code_import`)
- [`CL-PPR-DOM-010`](../paper/CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AIN-002`](CL-FLT-AIN-002.md) — 자연어 필터 프리셋 추천 및 Dry-Run 미리보기 REST 컨트롤러 (`filterassist/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
