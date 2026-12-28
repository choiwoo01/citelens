---
id: CL-PPR-DOM-013
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/DocumentType.java
reqs: [FR-101, FR-102]
pattern: ValueEnum
---

# CL-PPR-DOM-013 — `DocumentType`

## 1. 책임과 비책임 경계
- **책임:** 학술 문서 유형(`RESEARCH_ARTICLE`, `CONFERENCE_MAIN`, `SURVEY_REVIEW`, `WORKSHOP`, `PREPRINT`, `EXCLUDED_NOISE`) 열거형을 제공한다.
- **비책임:** 유형 판별 규칙 구현(`CL-PPR-DOM-017` 담당).

## 2. 공개 계약 및 불변식
- `V5` `papers.document_type` CHECK 제약 및 `openapi.yaml` `DocumentType`과 1:1 일치.

## 3. 적용 OOP 패턴 및 선택 근거
- 메인 학회·서베이·워크숍·비학술 노이즈를 명시적 Enum으로 분리해 검색 오탐을 차단한다.

## 4. 연관 컴포넌트 상호작용
- `CL-PPR-DOM-016`, `CL-PPR-DOM-017`, `CL-PPR-DOM-009`, `CL-PPR-DOM-010`이 사용한다.

## 5. 수정 시 에이전트 주의사항
- Enum 값 변경 시 DB CHECK 제약 및 프론트엔드 `paperTypes.ts` 동기화 필수.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-013`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/DocumentType.java`](../../../../backend/src/main/java/com/citelens/paper/domain/DocumentType.java) (`20줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-101`, `FR-102`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-004`](../filterassist/CL-FLT-AOU-004.md) — Dry-Run 샘플 논문 ResultSet을 PaperSummaryView로 명시적 매핑하는 행 매퍼 (`filterassist/adapter-out`)
- [`CL-ING-AOU-018`](../ingestion/CL-ING-AOU-018.md) — XXE 방어·크기 상한·오류 엔트리 거부·ID 일치 검증이 적용된 arXiv Atom XML 파서 (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 실시간 Paper Import 외부 식별자 대소문자 무관 조회·병합 리다이렉트 해석 및 요약 매핑 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-DOM-006`](../ingestion/CL-ING-DOM-006.md) — 실시간 Paper Import 결과 요약 불변 도메인 모델 (`ingestion/domain`)
- [`CL-PPR-AIN-002`](CL-PPR-AIN-002.md) — 고급 필터·분야 프로파일·동료심사·Keyset 페이징 논문 검색 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 어휘·벡터 검색 어댑터 공용 SQL SELECT/WHERE 조건 빌더 및 ResultSet 매퍼 (`paper/adapter-out`)
- [`CL-PPR-DOM-009`](CL-PPR-DOM-009.md) — 논문 고급 필터·분야 프로파일·동료심사 신뢰 조건 불변 record (`paper/domain`)
- [`CL-PPR-DOM-010`](CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`)
- [`CL-PPR-DOM-016`](CL-PPR-DOM-016.md) — 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record (`paper/domain`)
- [`CL-PPR-DOM-017`](CL-PPR-DOM-017.md) — 다중 신호(locations 전수·RetractionWatch·DOAJ·CWTS·DBLP) 기반 동료심사 및 문서유형 판정기 (`paper/domain`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 정밀 절삭 감지 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-DOM-003`](../dependencytree/CL-TRE-DOM-003.md) — DB 재귀 CTE 후보 노드 메타데이터(동료심사 상태·FWCI 포함) 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-004`](../dependencytree/CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java)
- [`backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java)
- [`backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
