---
id: CL-TRE-DOM-012
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/RetractionImpactReport.java
reqs: [FR-304]
pattern: ValueObject
---

# CL-TRE-DOM-012 — RetractionImpactReport

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 철회·우려 논문의 하위 1~3홉 인용 영향 반경(Blast Radius) 집계 결과 불변 record.
- **비책임 (Does NOT Own):** 재귀 CTE SQL 실행 및 HTTP 직렬화.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `countsByHop`과 `impactedPapers`는 방어적 불변 복사를 수행하며, `METHODOLOGY`/`RESULT` 의도는 `criticalDependency=true`로 표시한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 순수 도메인 값 객체로 API DTO와 영속 쿼리를 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `JdbcRetractionImpactAdapter`, `GetRetractionImpactHandler`, `RetractionImpactResponseDto`가 공유한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `openapi.yaml` `RetractionImpactResponse` 스키마와 1:1 일치를 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`)
- `2026-12-28`: CP1 감사 수정 (`F-08`) — 상한 절삭 여부 `truncated` 필드 추가

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-012`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/RetractionImpactReport.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/RetractionImpactReport.java) (`52줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-TRE-DOM-007`](CL-TRE-DOM-007.md) — 인용 간선의 지지·반박·언급·미분류 입장(Stance) 열거형 (`dependencytree/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-005`](CL-TRE-AIN-005.md) — RetractionImpactResponse OpenAPI 1:1 매핑 응답 DTO (`dependencytree/adapter-in`)
- [`CL-TRE-AOU-005`](CL-TRE-AOU-005.md) — statement_timeout(1s)·truncated 가드 기반 FORWARD 1~3홉 철회 영향 반경(<=100편) 집계 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-APP-003`](CL-TRE-APP-003.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 분석 핸들러 (`dependencytree/application`)
- [`CL-TRE-PIN-003`](CL-TRE-PIN-003.md) — 철회·우려 논문 하위 영향 반경 조회 유스케이스 포트 (`dependencytree/port-in`)
- [`CL-TRE-POU-005`](CL-TRE-POU-005.md) — 철회·우려 논문 하위 1~3홉 폭발 반경(FORWARD CTE) 조회 포트 (`dependencytree/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
