---
id: CL-FLT-APP-001
feature: filterassist
layer: application
file: backend/src/main/java/com/citelens/filterassist/application/service/PreviewFilterPresetsHandler.java
reqs: [FR-201, FR-202, FR-203, NFR-01, NFR-04, NFR-05]
pattern: UseCaseHandler
---

# CL-FLT-APP-001 — PreviewFilterPresetsHandler

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 입력 검증 → 질문 캐시 → LLM 호출(장애 시 `RuleBasedPresetFallback`, `degradedMode=true`) → 스탬피드 방지 Dry-Run 캐시 → `AutoRelaxationEngine` 오케스트레이션.
- **비책임 (Does NOT Own):** SQL 쿼리 실행, HTTP 직렬화, 외부 LLM 클라이언트 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `preview(Command command)` (단일 공개 메서드)
- **불변식 (Invariants):** 질문 길이 `2..500`. 외부 I/O 구간에 `@Transactional` 미적용. 폴백 결과는 질문 캐시에 저장하지 않음.
- **실패 / 예외 정책:** 입력 오류는 `DomainException(INVALID_REQUEST)`, LLM 장애는 규칙 기반 폴백으로 흡수.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** 1-UseCase-1-Handler
- **선택 이유:** 트랜잭션/외부 I/O 경계를 명확히 분리해 커넥션 풀 고갈을 방지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `FilterPresetLlmPort`, `FilterDryRunPort`, `FilterAssistCachePort`, `RuleBasedPresetFallback`, `AutoRelaxationEngine`, `NormalizedFilterHash`를 조합한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 공개 메서드를 2개 이상 추가하지 않는다. `tryAcquireDryRunLock`으로 받은 `Optional<String>` 토큰의 해제(`releaseDryRunLock(hash, token)`)는 항상 `finally`에서 `ifPresent`로 실행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-26`: Dry-Run 락 획득·해제를 `Optional<String>` 소유자 토큰 기반으로 변경
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `FR-203`, `NFR-01`, `NFR-04`, `NFR-05`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-APP-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/application/service/PreviewFilterPresetsHandler.java`](../../../../backend/src/main/java/com/citelens/filterassist/application/service/PreviewFilterPresetsHandler.java) (`154줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `application`
- **요구사항:** `FR-201`, `FR-202`, `FR-203`, `NFR-01`, `NFR-04`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-006`](CL-FLT-DOM-006.md) — 순서 불변 정규화 질문·필터 AST SHA-256 캐시 해시 생성기 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-007`](CL-FLT-DOM-007.md) — LLM 장애·429·타임아웃 시 결정론적 3종 프리셋 규칙 기반 폴백 생성기 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-008`](CL-FLT-DOM-008.md) — 과소 결과(2건 미만) 방지 3단계 조건 자동 완화 상태 머신(철회 제외 불변) (`filterassist/domain`, `code_import`)
- [`CL-FLT-PIN-001`](CL-FLT-PIN-001.md) — 자연어 필터 프리셋 추천·Dry-Run·자동 완화 유스케이스 인바운드 포트 (`filterassist/port-in`, `code_import`)
- [`CL-FLT-POU-001`](CL-FLT-POU-001.md) — 외부 LLM(Gemini) 3종 필터 프리셋 AST 생성 포트 (`filterassist/port-out`, `code_import`)
- [`CL-FLT-POU-002`](CL-FLT-POU-002.md) — PostgreSQL statement_timeout 가드 기반 고속 Dry-Run 집계 포트 (`filterassist/port-out`, `code_import`)
- [`CL-FLT-POU-003`](CL-FLT-POU-003.md) — 정규화 질문·Dry-Run 해시 캐시 및 스탬피드 방지 락 포트 (`filterassist/port-out`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
