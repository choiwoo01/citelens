---
id: CL-PPR-DOM-004
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/VenueTier.java
reqs: [FR-101, FR-102]
pattern: ValueEnum
---

# CL-PPR-DOM-004 — `VenueTier`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/paper/domain/VenueTier.java`
- **패턴 / 계층:** `ValueEnum` (`paper` / `domain`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `ValueEnum` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-PPR-DOM-004`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-101, FR-102`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/VenueTier.java`](../../../../backend/src/main/java/com/citelens/paper/domain/VenueTier.java) (`18줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-101`, `FR-102`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-001`](../filterassist/CL-FLT-AOU-001.md) — Gemini generateContent(flash-lite, thinkingLevel=minimal, CircuitBreaker) 프리셋 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-AOU-004`](../filterassist/CL-FLT-AOU-004.md) — Dry-Run 샘플 논문 ResultSet을 PaperSummaryView로 명시적 매핑하는 행 매퍼 (`filterassist/adapter-out`)
- [`CL-FLT-DOM-003`](../filterassist/CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`)
- [`CL-FLT-DOM-007`](../filterassist/CL-FLT-DOM-007.md) — LLM 장애·429·타임아웃 시 결정론적 3종 프리셋 규칙 기반 폴백 생성기 (`filterassist/domain`)
- [`CL-FLT-DOM-008`](../filterassist/CL-FLT-DOM-008.md) — 과소 결과(2건 미만) 방지 3단계 조건 자동 완화 상태 머신(철회 제외 불변) (`filterassist/domain`)
- [`CL-ING-AOU-004`](../ingestion/CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`)
- [`CL-ING-AOU-018`](../ingestion/CL-ING-AOU-018.md) — XXE 방어·크기 상한·오류 엔트리 거부·ID 일치 검증이 적용된 arXiv Atom XML 파서 (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 실시간 Paper Import 외부 식별자 대소문자 무관 조회·병합 리다이렉트 해석 및 요약 매핑 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-DOM-006`](../ingestion/CL-ING-DOM-006.md) — 실시간 Paper Import 결과 요약 불변 도메인 모델 (`ingestion/domain`)
- [`CL-PPR-AIN-002`](CL-PPR-AIN-002.md) — 고급 필터·분야 프로파일·동료심사·Keyset 페이징 논문 검색 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 어휘·벡터 검색 어댑터 공용 SQL SELECT/WHERE 조건 빌더 및 ResultSet 매퍼 (`paper/adapter-out`)
- [`CL-PPR-CFG-001`](CL-PPR-CFG-001.md) — venue-dictionary.json 로드 및 paper 도메인 정책 빈 조립 (`paper/config`)
- [`CL-PPR-DOM-005`](CL-PPR-DOM-005.md) — 학회·저널 별칭 사전 기반 VenueTier, ICORE 랭크, 워크숍 판별 정책 (`paper/domain`)
- [`CL-PPR-DOM-009`](CL-PPR-DOM-009.md) — 논문 고급 필터·분야 프로파일·동료심사 신뢰 조건 불변 record (`paper/domain`)
- [`CL-PPR-DOM-010`](CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`)
- [`CL-PPR-DOM-011`](CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`)
- [`CL-PPR-DOM-017`](CL-PPR-DOM-017.md) — 다중 신호(locations 전수·RetractionWatch·DOAJ·CWTS·DBLP) 기반 동료심사 및 문서유형 판정기 (`paper/domain`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 정밀 절삭 감지 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — statement_timeout(400ms) 가드 기반 Co-citation·Bibliographic Coupling 연관 논문 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — statement_timeout(1s)·truncated 가드 기반 FORWARD 1~3홉 철회 영향 반경(<=100편) 집계 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-DOM-003`](../dependencytree/CL-TRE-DOM-003.md) — DB 재귀 CTE 후보 노드 메타데이터(동료심사 상태·FWCI 포함) 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-004`](../dependencytree/CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-011`](../dependencytree/CL-TRE-DOM-011.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 결과 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-012`](../dependencytree/CL-TRE-DOM-012.md) — 철회·우려 논문의 하위 1~3홉 인용 영향 반경(Blast Radius) 분석 리포트 불변 record (`dependencytree/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java)
- [`backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java)
- [`backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java)
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
- [`backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
