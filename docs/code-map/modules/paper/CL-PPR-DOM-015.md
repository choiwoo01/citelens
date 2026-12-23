---
id: CL-PPR-DOM-015
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/TrustSignals.java
reqs: [FR-102, NFR-04]
pattern: ValueObject
---

# CL-PPR-DOM-015 — `TrustSignals`

## 1. 책임과 비책임 경계
- **책임:** 다중 학술 소스에서 수집한 동료심사·철회 판별 원시 신호를 불변 `record`로 보존하고 `with*` 복사 메서드를 제공한다.
- **비책임:** 최종 `ReviewStatus` 판정(`CL-PPR-DOM-017` 담당).

## 2. 공개 계약 및 불변식
- `empty()`, `withRetractionWatch(String nature)`, `withDoajVerified(boolean verified)`.

## 3. 적용 OOP 패턴 및 선택 근거
- 불변 `record` + `with*` 패턴으로 보강 어댑터 파이프라인 간 부작용 없는 상태 전이를 보장한다.

## 4. 연관 컴포넌트 상호작용
- `CL-ING-AOU-004`, `CL-ING-AOU-006`, `CL-ING-AOU-007`, `CL-PPR-DOM-017`이 사용한다.

## 5. 수정 시 에이전트 주의사항
- JSONB(`papers.trust_signals`)로 직렬화되므로 필드명 변경 시 기존 데이터 호환성을 확인한다.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-015`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/TrustSignals.java`](../../../../backend/src/main/java/com/citelens/paper/domain/TrustSignals.java) (`43줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-102`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-004`](../ingestion/CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`)
- [`CL-ING-AOU-006`](../ingestion/CL-ING-AOU-006.md) — Retraction Watch CSV 로컬 사전 기반 철회·우려 표명 구분 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-007`](../ingestion/CL-ING-AOU-007.md) — DOAJ OA 동료심사 저널 로컬 화이트리스트 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-009`](../ingestion/CL-ING-AOU-009.md) — DBLP CS/AI Spoke 보강 어댑터(DOI 조회·DBLP 별칭·워크숍 분리·CircuitBreaker/Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-010`](../ingestion/CL-ING-AOU-010.md) — Europe PMC BIOMED_HEALTH Spoke 플러그인(PMID/PMCID·MeSH·출판유형·OA JATS 보강) (`ingestion/adapter-out`)
- [`CL-PPR-DOM-016`](CL-PPR-DOM-016.md) — 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record (`paper/domain`)
- [`CL-PPR-DOM-017`](CL-PPR-DOM-017.md) — 다중 신호(locations 전수·RetractionWatch·DOAJ·CWTS·DBLP) 기반 동료심사 및 문서유형 판정기 (`paper/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
