---
id: CL-PPR-DOM-009
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/PaperFilterCriteria.java
reqs: [FR-101]
pattern: ValueObject
---

# CL-PPR-DOM-009 — `PaperFilterCriteria`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 논문 고급 필터 검색 조건 불변 record 및 범위 불변식 검증.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/paper/domain/PaperFilterCriteria.java`
- **패턴 / 계층:** `ValueObject` (`paper` / `domain`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `ValueObject` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-PPR-DOM-009`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-101`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-009`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/PaperFilterCriteria.java`](../../../../backend/src/main/java/com/citelens/paper/domain/PaperFilterCriteria.java) (`92줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-101`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-007`](CL-PPR-DOM-007.md) — 논문 검색 정렬 기준 열거형 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-008`](CL-PPR-DOM-008.md) — Base64 URL-safe Keyset 커서 인코딩·디코딩 불변 값 객체 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-012`](CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-013`](CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-AIN-002`](CL-PPR-AIN-002.md) — 고급 필터·분야 프로파일·동료심사·Keyset 페이징 논문 검색 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-AOU-001`](CL-PPR-AOU-001.md) — 동료심사 Partial Index·FWCI·Topics 및 Keyset 커서 기반 명시적 SQL 검색 어댑터 (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — pgvector Partial HNSW 코사인 거리 기반 Top-K 검색 및 임베딩 저장 어댑터 (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 어휘·벡터 검색 어댑터 공용 SQL SELECT/WHERE 조건 빌더 및 ResultSet 매퍼 (`paper/adapter-out`)
- [`CL-PPR-APP-001`](CL-PPR-APP-001.md) — 어휘 Keyset 검색·pgvector+RRF 하이브리드 검색·장애 폴백 유스케이스 핸들러 (`paper/application`)
- [`CL-PPR-PIN-001`](CL-PPR-PIN-001.md) — 고급 필터 및 Keyset 페이징 논문 검색 유스케이스 포트 (`paper/port-in`)
- [`CL-PPR-POU-001`](CL-PPR-POU-001.md) — 논문 검색 SQL 조회 아웃바운드 포트(CQRS Read Port) (`paper/port-out`)
- [`CL-PPR-POU-003`](CL-PPR-POU-003.md) — pgvector 코사인 유사도 Top-K 조회 및 임베딩 저장 아웃바운드 포트 (`paper/port-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
