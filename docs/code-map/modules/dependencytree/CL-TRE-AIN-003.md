---
id: CL-TRE-AIN-003
feature: dependencytree
layer: adapter-in
file: backend/src/main/java/com/citelens/dependencytree/adapter/in/web/RelatedWorksResponseDto.java
reqs: [FR-304]
pattern: ResponseDtoRecord
---

# CL-TRE-AIN-003 — RelatedWorksResponseDto

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `RelatedWorksResult`를 `openapi.yaml` `RelatedWorksResponse` JSON DTO로 명시적 변환한다.
- **비책임 (Does NOT Own):** 비즈니스 로직 및 HTTP 라우팅.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `from(RelatedWorksResult)` 정적 매퍼 메서드.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 불변 record + 명시적 Mapper로 리플렉션 복사를 배제한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `RelatedWorksController`가 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `openapi.yaml` `RelatedWorksResponse`와 필드명을 1:1 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-AIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/adapter/in/web/RelatedWorksResponseDto.java`](../../../../backend/src/main/java/com/citelens/dependencytree/adapter/in/web/RelatedWorksResponseDto.java) (`52줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `adapter-in`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-TRE-DOM-011`](CL-TRE-DOM-011.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 결과 불변 record (`dependencytree/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-004`](CL-TRE-AIN-004.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 조회 REST 컨트롤러 (`dependencytree/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
