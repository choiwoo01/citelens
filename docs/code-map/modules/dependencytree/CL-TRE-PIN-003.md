---
id: CL-TRE-PIN-003
feature: dependencytree
layer: port-in
file: backend/src/main/java/com/citelens/dependencytree/application/port/in/GetRetractionImpactUseCase.java
reqs: [FR-304]
pattern: InboundPort
---

# CL-TRE-PIN-003 — GetRetractionImpactUseCase

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 철회·우려 논문 하위 폭발 반경 조회 유스케이스 인바운드 포트.
- **비책임 (Does NOT Own):** SQL 및 HTTP 응답 매핑.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `execute(PaperId seedPaperId, int maxHops) -> RetractionImpactReport`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 1 UseCase = 1 InboundPort.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `RetractionImpactController`가 호출하고 `GetRetractionImpactHandler`가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 없음.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-PIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/application/port/in/GetRetractionImpactUseCase.java`](../../../../backend/src/main/java/com/citelens/dependencytree/application/port/in/GetRetractionImpactUseCase.java) (`18줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `port-in`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-012`](CL-TRE-DOM-012.md) — 철회·우려 논문의 하위 1~3홉 인용 영향 반경(Blast Radius) 분석 리포트 불변 record (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-006`](CL-TRE-AIN-006.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 조회 REST 컨트롤러 (`dependencytree/adapter-in`)
- [`CL-TRE-APP-003`](CL-TRE-APP-003.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 분석 핸들러 (`dependencytree/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
