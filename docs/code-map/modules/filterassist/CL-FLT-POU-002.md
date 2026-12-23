---
id: CL-FLT-POU-002
feature: filterassist
layer: port-out
file: backend/src/main/java/com/citelens/filterassist/application/port/out/FilterDryRunPort.java
reqs: [FR-202, NFR-01]
pattern: OutboundPort
---

# CL-FLT-POU-002 — FilterDryRunPort

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 필터 AST 조건의 예상 건수·제외 건수·연도 분포·샘플 2편을 고속 조회하는 아웃바운드 포트를 정의한다.
- **비책임 (Does NOT Own):** SQL 실행·`statement_timeout`·Redis 캐시는 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `DryRunMetrics executeDryRun(FilterPresetAst, DomainProfile, boolean)`
- **불변식 (Invariants):** 반환된 `samplePapers` 최대 2건.
- **실패 / 예외 정책:** 타임아웃 시 `APPROXIMATE` 모드 폴백 반환.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** OutboundPort (CQRS Read Port)
- **선택 이유:** 애플리케이션 계층이 PostgreSQL 세부 구문을 몰라도 되게 결합도를 낮춘다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PreviewFilterPresetsHandler`가 호출하고 `JdbcFilterDryRunAdapter`가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 철회 논문 제외 원칙은 어댑터 구현에서 항상 강제되어야 한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-202`, `NFR-01`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-POU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/application/port/out/FilterDryRunPort.java`](../../../../backend/src/main/java/com/citelens/filterassist/application/port/out/FilterDryRunPort.java) (`23줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `port-out`
- **요구사항:** `FR-202`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-002`](CL-FLT-AOU-002.md) — statement_timeout·LIMIT 1001 상한 집계·부분 인덱스·제외 논문 건수 Dry-Run 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-APP-001`](CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java)
<!-- AUTO-INDEX:END -->
