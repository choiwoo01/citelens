---
id: CL-TRE-APP-002
feature: dependencytree
layer: application
file: backend/src/main/java/com/citelens/dependencytree/application/service/GetRelatedWorksHandler.java
reqs: [FR-304, NFR-02]
pattern: UseCaseHandler
---

# CL-TRE-APP-002 — GetRelatedWorksHandler

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `limit` 클램핑(`1..15`), Redis 30분 캐시 조회, DB 집계, 타임아웃 강등 제외 캐시 저장 오케스트레이션.
- **비책임 (Does NOT Own):** SQL 및 Redis 직렬화.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 단일 공개 메서드 `execute(PaperId, int)`. 미존재 시 `PAPER_NOT_FOUND`, `timedOutFallback=true`는 캐시하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 1 UseCase = 1 Handler.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `RelatedWorksQueryPort`, `RelatedWorksCachePort`를 조합한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 공개 메서드를 2개 이상 두지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`, `NFR-02`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-APP-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/application/service/GetRelatedWorksHandler.java`](../../../../backend/src/main/java/com/citelens/dependencytree/application/service/GetRelatedWorksHandler.java) (`52줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `application`
- **요구사항:** `FR-304`, `NFR-02`

### 정방향 의존 문서 (`depends_on`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)
- [`CL-TRE-DOM-011`](CL-TRE-DOM-011.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 결과 불변 record (`dependencytree/domain`, `code_import`)
- [`CL-TRE-PIN-002`](CL-TRE-PIN-002.md) — Co-citation 및 Bibliographic Coupling 연관 논문 조회 유스케이스 포트 (`dependencytree/port-in`, `code_import`)
- [`CL-TRE-POU-003`](CL-TRE-POU-003.md) — Co-citation 및 Bibliographic Coupling 연관 논문 조회 포트 (`dependencytree/port-out`, `code_import`)
- [`CL-TRE-POU-004`](CL-TRE-POU-004.md) — 연관 논문 추천 결과 Redis 캐시(30분 TTL) 포트 (`dependencytree/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
