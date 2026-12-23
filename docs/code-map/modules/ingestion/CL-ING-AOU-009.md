---
id: CL-ING-AOU-009
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/DblpEnrichmentAdapter.java
reqs: [FR-102, FR-501, NFR-03, NFR-05]
pattern: StrategyEnricherAdapter
---

# CL-ING-AOU-009 — `DblpEnrichmentAdapter`

## 1. 책임과 비책임 경계
- **책임:** `CS_AI` 프로파일 논문에 대해 DBLP `publ` API를 DOI로 조회해 `DBLP` 별칭, 메인 학회/워크숍 여부, `dblpVerified=true` 신호를 보강한다.
- **비책임:** 인용 간선 수집(DBLP는 인용 데이터를 제공하지 않음).

## 2. 공개 계약 및 불변식
- `supports(DomainProfile)` -> `CS_AI`만 `true`. `Resilience4j` `CircuitBreaker` + `SemaphoreBulkhead(1)` + `ExternalRateLimiterPort` 보호. `429`/장애/비활성화 시 원본 draft 그대로 반환.

## 3. 적용 OOP 패턴 및 선택 근거
- `PaperEnrichmentPort` Strategy 구현으로 코어 수집 로직 수정 없이 CS/AI 권위 보강을 플러그인화한다(`ADR-007`).

## 4. 연관 컴포넌트 상호작용
- `CL-ING-APP-001`이 `CS_AI` 논문 배치에 호출하며, `CL-PPR-DOM-017`을 재실행한다.

## 5. 수정 시 에이전트 주의사항
- `key`에 `/ws/` 포함 또는 venue에 `workshop`/`findings` 포함 시 `isWorkshop=true`로 태깅.

## 6. 변경 이력
- `2026-12-23`: Stage B (`FR-501`) 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-009`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/DblpEnrichmentAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/DblpEnrichmentAdapter.java) (`152줄`, `java`)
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
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
<!-- AUTO-INDEX:END -->
