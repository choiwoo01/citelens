---
id: CL-FLT-AIN-002
feature: filterassist
layer: adapter-in
file: backend/src/main/java/com/citelens/filterassist/adapter/in/web/FilterAssistController.java
reqs: [FR-201, FR-202, FR-203, NFR-01]
pattern: RestController
---

# CL-FLT-AIN-002 — FilterAssistController

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/filter-assist/preview` 요청 바인딩, 기본값(`CS_AI`, `peerReviewedOnly=true`) 적용, 유스케이스 위임.
- **비책임 (Does NOT Own):** 비즈니스 검증·캐시·LLM 호출·트랜잭션(`@Transactional` 금지).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `POST /api/v1/filter-assist/preview`
- **불변식 (Invariants):** `domainProfile` 미지정 시 `CS_AI`, `peerReviewedOnly` 미지정 시 `true`.
- **실패 / 예외 정책:** 전역 `GlobalProblemExceptionHandler`가 RFC 7807 응답으로 변환한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Thin RestController
- **선택 이유:** 프론트엔드 `filterAssistApi.ts`와 `@citelens-endpoints` 크로스스택 자동 링크를 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PreviewFilterPresetsUseCase`를 호출하고 `FilterAssistResponseDto`를 반환한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `@Transactional` 및 `adapter.out` 의존을 추가하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `FR-203`, `NFR-01`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-AIN-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/adapter/in/web/FilterAssistController.java`](../../../../backend/src/main/java/com/citelens/filterassist/adapter/in/web/FilterAssistController.java) (`43줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `adapter-in`
- **요구사항:** `FR-201`, `FR-202`, `FR-203`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-AIN-001`](CL-FLT-AIN-001.md) — FilterAssistPreviewResponse OpenAPI 1:1 매핑 응답 DTO 및 명시적 Mapper (`filterassist/adapter-in`, `declared`)
- [`CL-FLT-PIN-001`](CL-FLT-PIN-001.md) — 자연어 필터 프리셋 추천·Dry-Run·자동 완화 유스케이스 인바운드 포트 (`filterassist/port-in`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-API-001`](CL-FLT-API-001.md) — 공유 엔드포인트 `POST /api/v1/filter-assist/preview` (`filterassist/api`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
