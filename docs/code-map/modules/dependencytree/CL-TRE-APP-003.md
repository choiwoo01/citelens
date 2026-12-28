---
id: CL-TRE-APP-003
feature: dependencytree
layer: application
file: backend/src/main/java/com/citelens/dependencytree/application/service/GetRetractionImpactHandler.java
reqs: [FR-304]
pattern: UseCaseHandler
---

# CL-TRE-APP-003 — GetRetractionImpactHandler

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `hops` 범위 검증(`1..3`) 및 철회 폭발 반경 조회 위임.
- **비책임 (Does NOT Own):** SQL CTE 실행.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 단일 공개 메서드 `execute(PaperId, int)`. `hops` 범위 위반 시 `INVALID_REQUEST`, 미존재 시 `PAPER_NOT_FOUND`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 1 UseCase = 1 Handler.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `RetractionImpactQueryPort`를 호출한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 공개 메서드를 2개 이상 두지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-APP-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/application/service/GetRetractionImpactHandler.java`](../../../../backend/src/main/java/com/citelens/dependencytree/application/service/GetRetractionImpactHandler.java) (`40줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `application`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-012`](CL-TRE-DOM-012.md) — 철회·우려 논문의 하위 1~3홉 인용 영향 반경(Blast Radius) 분석 리포트 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-PIN-003`](CL-TRE-PIN-003.md) — 철회·우려 논문 하위 영향 반경 조회 유스케이스 포트 (`dependencytree/port-in`, `code_import`)
- [`CL-TRE-POU-005`](CL-TRE-POU-005.md) — 철회·우려 논문 하위 1~3홉 폭발 반경(FORWARD CTE) 조회 포트 (`dependencytree/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
