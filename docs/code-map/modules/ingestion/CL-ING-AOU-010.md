---
id: CL-ING-AOU-010
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/EuropePmcEnrichmentAdapter.java
reqs: [FR-102, FR-501, NFR-03, NFR-05]
pattern: StrategyEnricherAdapter
---

# CL-ING-AOU-010 — EuropePmcEnrichmentAdapter

## 1. 책임과 비책임 경계
- **책임:** `BIOMED_HEALTH` 프로파일 논문에 대해 Europe PMC REST API에서 `PMID`/`PMCID`, `MeSH` 용어, 출판 유형(`Clinical Trial`/`Systematic Review`/`Retracted Publication`), OA JATS 가능 여부를 보강한다.
- **비책임:** 코어 수집·검색·트리 파이프라인 변경(기존 코어 코드 수정 0줄로 플러그인 확장).

## 2. 공개 계약 및 불변식
- `supports(BIOMED_HEALTH)` 전용. `ExternalRateLimiterPort` + `CircuitBreaker` + `Bulkhead(2)` 보호. 오류 시 원본 draft 그대로 반환.

## 3. 적용 OOP 패턴 및 선택 근거
- Strategy 플러그인 패턴으로 OCP(개방-폐쇄 원칙, `ADR-007`)를 정량 증명한다.

## 4. 연관 컴포넌트 상호작용
- `IngestSeedCorpusHandler`가 `List<PaperEnrichmentPort>`로 자동 발견해 호출한다.

## 5. 수정 시 에이전트 주의사항
- `Retracted Publication` 감지 시 반드시 `PeerReviewStatusClassifier`를 재실행해 `RETRACTED`로 갱신한다.

## 6. 변경 이력
- `2026-12-23`: 최초 작성 (`FR-102`, `FR-501`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-010`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/EuropePmcEnrichmentAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/EuropePmcEnrichmentAdapter.java) (`170줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-102`, `FR-501`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-POU-003`](CL-ING-POU-003.md) — Hub-and-Spoke 분야별·신뢰성 보강(Enrichment) 어댑터 전략 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-004`](CL-ING-POU-004.md) — 외부 학술 API 중앙 토큰 버킷 Rate Limiter 포트 (`ingestion/port-out`, `code_import`)
- [`CL-PPR-DOM-003`](../paper/CL-PPR-DOM-003.md) — 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-015`](../paper/CL-PPR-DOM-015.md) — 다중 학술 소스 신뢰성 판별 원시 신호 불변 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-016`](../paper/CL-PPR-DOM-016.md) — 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-017`](../paper/CL-PPR-DOM-017.md) — 다중 신호(locations 전수·RetractionWatch·DOAJ·CWTS·DBLP) 기반 동료심사 및 문서유형 판정기 (`paper/domain`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java)
<!-- AUTO-INDEX:END -->
