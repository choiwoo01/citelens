---
id: CL-ING-AOU-006
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/RetractionWatchCatalogAdapter.java
reqs: [FR-102, NFR-03, NFR-04]
pattern: LocalCatalogEnricher
---

# CL-ING-AOU-006 — `RetractionWatchCatalogAdapter`

## 1. 책임과 비책임 경계
- **책임:** Crossref 호스팅 Retraction Watch CSV(`data/retraction-watch-sample.csv`)를 기동 시 로드해 DOI 매칭으로 확정 철회·우려 표명·정정을 구분하고 `PeerReviewStatusClassifier`를 재실행한다.
- **비책임:** 실시간 외부 Crossref API 호출.

## 2. 공개 계약 및 불변식
- `supports(DomainProfile)` -> `true` (전 분야 공통 적용). `Expression of concern`은 `CONCERN_FLAGGED`로 보정.

## 3. 적용 OOP 패턴 및 선택 근거
- 로컬 무료 CSV 사전으로 외부 API 호출 0건·결정론적 429 방지를 달성한다(`ADR-007`).

## 4. 연관 컴포넌트 상호작용
- `CL-ING-APP-001`이 배치 보강 단계에서 호출한다.

## 5. 수정 시 에이전트 주의사항
- 운영 전환 시 일 배치로 `crossref/retraction-watch-data` 전체 CSV를 공급하도록 외부 경로 옵션 확장 가능.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성 (`ADR-007`, `ADR-008`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-006`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/RetractionWatchCatalogAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/RetractionWatchCatalogAdapter.java) (`102줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-102`, `NFR-03`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-POU-003`](CL-ING-POU-003.md) — Hub-and-Spoke 분야별·신뢰성 보강(Enrichment) 어댑터 전략 포트 (`ingestion/port-out`, `code_import`)
- [`CL-PPR-DOM-003`](../paper/CL-PPR-DOM-003.md) — 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-015`](../paper/CL-PPR-DOM-015.md) — 다중 학술 소스 신뢰성 판별 원시 신호 불변 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-016`](../paper/CL-PPR-DOM-016.md) — 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-017`](../paper/CL-PPR-DOM-017.md) — 다중 신호(locations 전수·RetractionWatch·DOAJ·CWTS·DBLP) 기반 동료심사 및 문서유형 판정기 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
<!-- AUTO-INDEX:END -->
