---
id: CL-PPR-DOM-016
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/PaperIntegrityMetadata.java
reqs: [FR-101, FR-102, NFR-04]
pattern: ValueObject
---

# CL-PPR-DOM-016 — `PaperIntegrityMetadata`

## 1. 책임과 비책임 경계
- **책임:** 분야 프로파일, `primaryField`/`primarySubfield`, `topics`, `documentType`, `reviewStatus`, 철회 정보, `fwci`, `citedByPercentile`, `trustSignals`를 하나의 불변 `record`로 묶는다.
- **비책임:** SQL 바인딩 및 외부 API 파싱.

## 2. 공개 계약 및 불변식
- `citedByPercentile`은 `null` 또는 `0..100` 범위. `defaultPreprint()`, `withClassification(...)` 제공.

## 3. 적용 OOP 패턴 및 선택 근거
- `NormalizedPaperDraft`의 파라미터 폭발을 방지하고 신뢰성 필드를 응집된 값 객체로 분리한다.

## 4. 연관 컴포넌트 상호작용
- `CL-PPR-DOM-011`, `CL-ING-AOU-004`, `CL-ING-AOU-005`, `CL-ING-AOU-006`, `CL-ING-AOU-007`이 사용한다.

## 5. 수정 시 에이전트 주의사항
- `topics`는 생성자에서 `List.copyOf`로 방어적 복사된다.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-016`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/PaperIntegrityMetadata.java`](../../../../backend/src/main/java/com/citelens/paper/domain/PaperIntegrityMetadata.java) (`56줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-101`, `FR-102`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-012`](CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-013`](CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-014`](CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `declared`)
- [`CL-PPR-DOM-015`](CL-PPR-DOM-015.md) — 다중 학술 소스 신뢰성 판별 원시 신호 불변 record (`paper/domain`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-004`](../ingestion/CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`)
- [`CL-ING-AOU-005`](../ingestion/CL-ING-AOU-005.md) — 다중 행 INSERT ... RETURNING SQL 생성 및 V5 신뢰성 컬럼 PreparedStatement 바인더 (`ingestion/adapter-out`)
- [`CL-ING-AOU-006`](../ingestion/CL-ING-AOU-006.md) — Retraction Watch CSV 로컬 사전 기반 철회·우려 표명 구분 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-007`](../ingestion/CL-ING-AOU-007.md) — DOAJ OA 동료심사 저널 로컬 화이트리스트 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-009`](../ingestion/CL-ING-AOU-009.md) — DBLP CS/AI Spoke 보강 어댑터(DOI 조회·DBLP 별칭·워크숍 분리·CircuitBreaker/Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-010`](../ingestion/CL-ING-AOU-010.md) — Europe PMC BIOMED_HEALTH Spoke 플러그인(PMID/PMCID·MeSH·출판유형·OA JATS 보강) (`ingestion/adapter-out`)
- [`CL-ING-AOU-018`](../ingestion/CL-ING-AOU-018.md) — XXE 방어·크기 상한·오류 엔트리 거부·ID 일치 검증이 적용된 arXiv Atom XML 파서 (`ingestion/adapter-out`)
- [`CL-PPR-DOM-011`](CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
<!-- AUTO-INDEX:END -->
