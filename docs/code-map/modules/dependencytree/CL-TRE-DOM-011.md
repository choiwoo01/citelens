---
id: CL-TRE-DOM-011
feature: dependencytree
layer: domain
file: backend/src/main/java/com/citelens/dependencytree/domain/RelatedWorksResult.java
reqs: [FR-304]
pattern: ValueObject
---

# CL-TRE-DOM-011 — RelatedWorksResult

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Co-citation(Prior Works) 및 Bibliographic Coupling(Derivative Works) 연관 논문 추천 결과 불변 모델.
- **비책임 (Does NOT Own):** SQL 집계 및 Redis 직렬화.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `timedOutFallback(seedPaperId)` 팩토리로 `57014` 타임아웃 시 안전한 강등 응답을 생성한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 불변 record + `withCacheHit` 복사로 캐시 계층과의 결합도를 낮춘다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `RelatedWorksQueryPort`, `RelatedWorksCachePort`, `GetRelatedWorksHandler`, `RelatedWorksResponseDto`가 공유한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 필드 변경 시 Redis 캐시 키 버전(`citelens:related:v1:`)을 상향한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: 최초 작성 (`FR-304`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-TRE-DOM-011`
- **소스 파일:** [`backend/src/main/java/com/citelens/dependencytree/domain/RelatedWorksResult.java`](../../../../backend/src/main/java/com/citelens/dependencytree/domain/RelatedWorksResult.java) (`48줄`, `java`)
- **Bounded Context / Layer:** `dependencytree` / `domain`
- **요구사항:** `FR-304`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-TRE-AIN-003`](CL-TRE-AIN-003.md) — RelatedWorksResponse OpenAPI 1:1 매핑 응답 DTO (`dependencytree/adapter-in`)
- [`CL-TRE-AOU-003`](CL-TRE-AOU-003.md) — statement_timeout(400ms) 가드 기반 Co-citation·Bibliographic Coupling 연관 논문 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-004`](CL-TRE-AOU-004.md) — 연관 논문 추천 결과 Redis JSON 캐시 어댑터(TTL 30분, 장애 시 Bypass) (`dependencytree/adapter-out`)
- [`CL-TRE-APP-002`](CL-TRE-APP-002.md) — Redis 30분 캐시 및 타임아웃 가드 기반 연관 논문 추천 핸들러 (`dependencytree/application`)
- [`CL-TRE-PIN-002`](CL-TRE-PIN-002.md) — Co-citation 및 Bibliographic Coupling 연관 논문 조회 유스케이스 포트 (`dependencytree/port-in`)
- [`CL-TRE-POU-003`](CL-TRE-POU-003.md) — Co-citation 및 Bibliographic Coupling 연관 논문 조회 포트 (`dependencytree/port-out`)
- [`CL-TRE-POU-004`](CL-TRE-POU-004.md) — 연관 논문 추천 결과 Redis 캐시(30분 TTL) 포트 (`dependencytree/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/GraphDeepeningIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/GraphDeepeningIntegrationTest.java)
<!-- AUTO-INDEX:END -->
