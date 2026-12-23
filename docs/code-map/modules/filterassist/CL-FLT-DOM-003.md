---
id: CL-FLT-DOM-003
feature: filterassist
layer: domain
file: backend/src/main/java/com/citelens/filterassist/domain/FilterPresetAst.java
reqs: [FR-201, FR-202, NFR-04]
pattern: ValueObject
---

# CL-FLT-DOM-003 — FilterPresetAst

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** LLM·폴백이 생성한 필터 프리셋 조건을 화이트리스트 기반으로 정제·불변식 검증하고 완화용 `with*` 메서드를 제공한다.
- **비책임 (Does NOT Own):** SQL 문 생성 및 캐시 저장은 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `record FilterPresetAst`, `withHasCode`, `withCitationsAndTiers`, `withBroadenedScope`, `withKeywords`
- **불변식 (Invariants):** `ALLOWED_CATEGORIES` 외부 카테고리 제거, 키워드 영숫자/공백 외 문자 제거 및 최대 4개, 연도 `[1990, 2100]` 클램핑 및 `yearFrom <= yearTo`, `hasCode`는 `true | null`, `minCitations >= 0`.
- **실패 / 예외 정책:** `presetType == null`이면 `IllegalArgumentException`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Immutable Value Object `record`
- **선택 이유:** 프롬프트 인젝션이나 비허용 연산자가 SQL 계층에 도달하기 전에 도메인 경계에서 원천 차단한다(`ADR-006`).

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `NormalizedFilterHash`, `AutoRelaxationEngine`, `GeminiFilterAssistAdapter`, `JdbcFilterDryRunAdapter`가 이 불변 AST를 공유한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `ALLOWED_CATEGORIES` 변경 시 `prompts/filter-assist-v1.0.json`과 동기화한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `NFR-04`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-DOM-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/domain/FilterPresetAst.java`](../../../../backend/src/main/java/com/citelens/filterassist/domain/FilterPresetAst.java) (`183줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `domain`
- **요구사항:** `FR-201`, `FR-202`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-001`](CL-FLT-DOM-001.md) — 자연어 필터 추천 3종 프리셋 유형 열거형 (`filterassist/domain`, `declared`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-007`](../paper/CL-PPR-DOM-007.md) — 논문 검색 정렬 기준 열거형 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AIN-001`](CL-FLT-AIN-001.md) — FilterAssistPreviewResponse OpenAPI 1:1 매핑 응답 DTO 및 명시적 Mapper (`filterassist/adapter-in`)
- [`CL-FLT-AOU-001`](CL-FLT-AOU-001.md) — Gemini generateContent(flash-lite, thinkingLevel=minimal, CircuitBreaker) 프리셋 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-AOU-002`](CL-FLT-AOU-002.md) — statement_timeout·LIMIT 1001 상한 집계·부분 인덱스·제외 논문 건수 Dry-Run 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-AOU-003`](CL-FLT-AOU-003.md) — 필터 추천 질문·Dry-Run 해시 Redis JSON 캐시 및 SET NX 스탬피드 락 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-APP-001`](CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`)
- [`CL-FLT-DOM-006`](CL-FLT-DOM-006.md) — 순서 불변 정규화 질문·필터 AST SHA-256 캐시 해시 생성기 (`filterassist/domain`)
- [`CL-FLT-DOM-007`](CL-FLT-DOM-007.md) — LLM 장애·429·타임아웃 시 결정론적 3종 프리셋 규칙 기반 폴백 생성기 (`filterassist/domain`)
- [`CL-FLT-DOM-008`](CL-FLT-DOM-008.md) — 과소 결과(2건 미만) 방지 3단계 조건 자동 완화 상태 머신(철회 제외 불변) (`filterassist/domain`)
- [`CL-FLT-POU-001`](CL-FLT-POU-001.md) — 외부 LLM(Gemini) 3종 필터 프리셋 AST 생성 포트 (`filterassist/port-out`)
- [`CL-FLT-POU-002`](CL-FLT-POU-002.md) — PostgreSQL statement_timeout 가드 기반 고속 Dry-Run 집계 포트 (`filterassist/port-out`)
- [`CL-FLT-POU-003`](CL-FLT-POU-003.md) — 정규화 질문·Dry-Run 해시 캐시 및 스탬피드 방지 락 포트 (`filterassist/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java)
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
