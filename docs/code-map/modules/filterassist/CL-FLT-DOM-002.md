---
id: CL-FLT-DOM-002
feature: filterassist
layer: domain
file: backend/src/main/java/com/citelens/filterassist/domain/CountMode.java
reqs: [FR-202]
pattern: ValueEnum
---

# CL-FLT-DOM-002 — CountMode

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Dry-Run 예상 건수 산정 방식(`EXACT`, `CAPPED`, `APPROXIMATE`)을 명시한다.
- **비책임 (Does NOT Own):** SQL 상한 쿼리 및 통계 근사치 조회 로직은 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `enum CountMode`
- **불변식 (Invariants):** `LIMIT 1001` 초과 시 `CAPPED`, 타임아웃 폴백 시 `APPROXIMATE`.
- **실패 / 예외 정책:** 없음.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** ValueEnum
- **선택 이유:** 정밀도 vs 지연 트레이드오프(`ADR-006`)를 API 계약으로 투명하게 노출한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `FilterAssistPreview.DryRunMetrics`와 `JdbcFilterDryRunAdapter`에서 산출되어 UI 배지로 표시된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `openapi.yaml` `CountMode` enum과 1:1 일치해야 한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-202`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-DOM-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/domain/CountMode.java`](../../../../backend/src/main/java/com/citelens/filterassist/domain/CountMode.java) (`17줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `domain`
- **요구사항:** `FR-202`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-002`](CL-FLT-AOU-002.md) — statement_timeout·LIMIT 1001 상한 집계·부분 인덱스·제외 논문 건수 Dry-Run 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java)
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
