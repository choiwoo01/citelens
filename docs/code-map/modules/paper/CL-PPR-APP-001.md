---
id: CL-PPR-APP-001
feature: paper
layer: application
file: backend/src/main/java/com/citelens/paper/application/service/SearchPapersQueryHandler.java
reqs: [FR-101, NFR-01]
pattern: UseCaseHandler
---

# CL-PPR-APP-001 — `SearchPapersQueryHandler`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 고급 필터 검색 및 limit+1 Keyset 커서 생성 유스케이스 핸들러.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/paper/application/service/SearchPapersQueryHandler.java`
- **패턴 / 계층:** `UseCaseHandler` (`paper` / `application`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `UseCaseHandler` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-PPR-APP-001`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-101, NFR-01`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-APP-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/application/service/SearchPapersQueryHandler.java`](../../../../backend/src/main/java/com/citelens/paper/application/service/SearchPapersQueryHandler.java) (`89줄`, `java`)
- **Bounded Context / Layer:** `paper` / `application`
- **요구사항:** `FR-101`, `NFR-01`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-007`](CL-PPR-DOM-007.md) — 논문 검색 정렬 기준 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-008`](CL-PPR-DOM-008.md) — Base64 URL-safe Keyset 커서 인코딩·디코딩 불변 값 객체 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-009`](CL-PPR-DOM-009.md) — 논문 고급 필터·분야 프로파일·동료심사 신뢰 조건 불변 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-010`](CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-018`](CL-PPR-DOM-018.md) — 순수 Java 21 k=60 Reciprocal Rank Fusion(RRF) 어휘·벡터 순위 융합기 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-019`](CL-PPR-DOM-019.md) — 768차원 L2 정규화 임베딩 벡터 불변 값 객체 및 pgvector 리터럴 변환기 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-020`](CL-PPR-DOM-020.md) — 논문 검색 실행 모드(LEXICAL, HYBRID_RRF, LEXICAL_FALLBACK) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-PIN-001`](CL-PPR-PIN-001.md) — 고급 필터 및 Keyset 페이징 논문 검색 유스케이스 포트 (`paper/port-in`, `code_import`)
- [`CL-PPR-POU-001`](CL-PPR-POU-001.md) — 논문 검색 SQL 조회 아웃바운드 포트(CQRS Read Port) (`paper/port-out`, `code_import`)
- [`CL-PPR-POU-002`](CL-PPR-POU-002.md) — 질의·문서 텍스트를 768차원 임베딩 벡터로 변환하는 아웃바운드 포트 (`paper/port-out`, `code_import`)
- [`CL-PPR-POU-003`](CL-PPR-POU-003.md) — pgvector 코사인 유사도 Top-K 조회 및 임베딩 저장 아웃바운드 포트 (`paper/port-out`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
