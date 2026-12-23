---
id: CL-FLT-DOM-005
feature: filterassist
layer: domain
file: backend/src/main/java/com/citelens/filterassist/domain/FilterAssistPreview.java
reqs: [FR-201, FR-202, FR-203]
pattern: DomainAggregate
---

# CL-FLT-DOM-005 — FilterAssistPreview

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 3종 프리셋 미리보기 응답(`degradedMode`, `promptVersion`, `presets`)과 내부 `YearlyCount`, `DryRunMetrics`, `PresetPreview` 불변 모델을 정의한다.
- **비책임 (Does NOT Own):** HTTP 직렬화 및 캐시 I/O는 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `FilterAssistPreview`, `DryRunMetrics.withCacheHit(boolean)`, `PresetPreview`, `YearlyCount`
- **불변식 (Invariants):** 모든 건수는 `>= 0`, `promptVersion` non-blank, 컬렉션은 `List.copyOf`로 불변 복사.
- **실패 / 예외 정책:** `promptVersion` blank 시 `IllegalArgumentException`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** DomainAggregate (불변 `record`)
- **선택 이유:** 캐시 히트 플래그만 불변 복사(`withCacheHit`)로 토글해 사이드 이펙트를 제거한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `PreviewFilterPresetsUseCase` 반환 타입이며 `FilterAssistResponseDto`로 1:1 매핑된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `DryRunMetrics` 필드 변경 시 Redis JSON 호환성을 고려한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-201`, `FR-202`, `FR-203`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-DOM-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/domain/FilterAssistPreview.java`](../../../../backend/src/main/java/com/citelens/filterassist/domain/FilterAssistPreview.java) (`76줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `domain`
- **요구사항:** `FR-201`, `FR-202`, `FR-203`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-001`](CL-FLT-DOM-001.md) — 자연어 필터 추천 3종 프리셋 유형 열거형 (`filterassist/domain`, `declared`)
- [`CL-FLT-DOM-002`](CL-FLT-DOM-002.md) — Dry-Run 예상 건수 산정 모드(EXACT, CAPPED, APPROXIMATE) 열거형 (`filterassist/domain`, `declared`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `declared`)
- [`CL-FLT-DOM-004`](CL-FLT-DOM-004.md) — 과소 결과 자동 완화 이력 단일 단계 이벤트 불변 record (`filterassist/domain`, `declared`)
- [`CL-PPR-DOM-010`](../paper/CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AIN-001`](CL-FLT-AIN-001.md) — FilterAssistPreviewResponse OpenAPI 1:1 매핑 응답 DTO 및 명시적 Mapper (`filterassist/adapter-in`)
- [`CL-FLT-AOU-002`](CL-FLT-AOU-002.md) — statement_timeout·LIMIT 1001 상한 집계·부분 인덱스·제외 논문 건수 Dry-Run 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-AOU-003`](CL-FLT-AOU-003.md) — 필터 추천 질문·Dry-Run 해시 Redis JSON 캐시 및 SET NX 스탬피드 락 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-APP-001`](CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)
- [`CL-FLT-DOM-008`](CL-FLT-DOM-008.md) — 과소 결과(2건 미만) 방지 3단계 조건 자동 완화 상태 머신(철회 제외 불변) (`filterassist/domain`)
- [`CL-FLT-PIN-001`](CL-FLT-PIN-001.md) — 자연어 필터 프리셋 추천·Dry-Run·자동 완화 유스케이스 인바운드 포트 (`filterassist/port-in`)
- [`CL-FLT-POU-002`](CL-FLT-POU-002.md) — PostgreSQL statement_timeout 가드 기반 고속 Dry-Run 집계 포트 (`filterassist/port-out`)
- [`CL-FLT-POU-003`](CL-FLT-POU-003.md) — 정규화 질문·Dry-Run 해시 캐시 및 스탬피드 방지 락 포트 (`filterassist/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java)
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
