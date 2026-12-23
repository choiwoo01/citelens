---
id: CL-FLT-AOU-001
feature: filterassist
layer: adapter-out
file: backend/src/main/java/com/citelens/filterassist/adapter/out/external/GeminiFilterAssistAdapter.java
reqs: [FR-201, NFR-01, NFR-03, NFR-05]
pattern: ExternalLlmAdapter
---

# CL-FLT-AOU-001 — GeminiFilterAssistAdapter

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `gemini-3.5-flash-lite` + `thinkingLevel=minimal` + `responseJsonSchema` + `x-goog-api-key` + Resilience4j 서킷 브레이커 기반 3종 프리셋 호출 및 엄격 파싱.
- **비책임 (Does NOT Own):** 폴백 전략 선택 및 캐시 저장은 핸들러가 소유한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `generatePresets(...)`
- **불변식 (Invariants):** 타임아웃(연결 1.5s / 읽기 2.0s), 중복 없는 3종 `PresetType` 필수, 에러 메시지에 API 키 미포함.
- **실패 / 예외 정책:** 키 누락·서킷 오픈·HTTP 오류·파싱 실패 시 `DomainException(EXTERNAL_LLM_ERROR)`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ExternalLlmAdapter + CircuitBreaker
- **선택 이유:** 429·지연 스파이크 시 빠르게 서킷을 열어 대기 지연을 차단한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `prompts/filter-assist-v1.0.json`과 `CiteLensRuntimeProperties`를 읽어 요청 본문을 구성한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 로그·예외 문자열에 `apiKey` 값을 절대 삽입하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `NFR-01`, `NFR-03`, `NFR-05`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-AOU-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/adapter/out/external/GeminiFilterAssistAdapter.java`](../../../../backend/src/main/java/com/citelens/filterassist/adapter/out/external/GeminiFilterAssistAdapter.java) (`186줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `adapter-out`
- **요구사항:** `FR-201`, `NFR-01`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-001`](CL-FLT-DOM-001.md) — 자연어 필터 추천 3종 프리셋 유형 열거형 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `code_import`)
- [`CL-FLT-POU-001`](CL-FLT-POU-001.md) — 외부 LLM(Gemini) 3종 필터 프리셋 AST 생성 포트 (`filterassist/port-out`, `code_import`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-007`](../paper/CL-PPR-DOM-007.md) — 논문 검색 정렬 기준 열거형 (`paper/domain`, `code_import`)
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
