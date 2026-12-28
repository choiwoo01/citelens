---
id: CL-TRE-PIN-002
feature: dependencytree
layer: port-in
file: backend/src/main/java/com/citelens/dependencytree/application/port/in/GetRelatedWorksUseCase.java
reqs: [FR-304]
pattern: InboundPort
---

# CL-TRE-PIN-002 — GetRelatedWorksUseCase

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 연관 논문 추천 조회 유스케이스 인바운드 포트.
- **비책임 (Does NOT Own):** 캐시·SQL 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `execute(PaperId seedPaperId, int limit) -> RelatedWorksResult`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 1 UseCase = 1 InboundPort.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `RelatedWorksController`가 호출하고 `GetRelatedWorksHandler`가 구현한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 없음.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-PIN-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/application/port/in/GetRelatedWorksUseCase.java`](../../../../backend/src/main/java/com/citelens/dependencytree/application/port/in/GetRelatedWorksUseCase.java) (`18줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `port-in`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-011`](CL-TRE-DOM-011.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 결과 불변 record (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-004`](CL-TRE-AIN-004.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 조회 REST 컨트롤러 (`dependencytree/adapter-in`)
- [`CL-TRE-APP-002`](CL-TRE-APP-002.md) — Redis 30분 캐시 및 타임아웃 가드 기반 연관 논문 추천 핸들러 (`dependencytree/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
