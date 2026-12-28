---
id: CL-ING-AOU-011
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/external/SemanticScholarEnrichmentAdapter.java
reqs: [FR-102, FR-301, FR-501, NFR-03, NFR-05]
pattern: StrategyEnricherAdapter
---

# CL-ING-AOU-011 — `SemanticScholarEnrichmentAdapter`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `S2_API_KEY`가 설정되고 활성화된 경우 Semantic Scholar `/graph/v1/paper/batch` 엔드포인트를 최대 100건 청크로 호출해 `ExternalIdType.S2`, `citationCount`, `influentialCitationCount`, 누락 `oaPdfUrl`을 보강한다.
- **비책임 (Does NOT Own):** 논문 영속화, 동료심사 상태 머신 판정, 참고문헌 그래프 재귀 탐색.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드:** `adapterName()` (`"semantic-scholar-batch-spoke"`), `supports(DomainProfile)` (`true`), `enrichBatch(List<NormalizedPaperDraft>)`.
- **불변식:**
  - `s2.enabled == false` 또는 `S2_API_KEY`가 공백이면 외부 HTTP 요청 **0회**로 원본 목록을 그대로 반환한다.
  - 인증은 반드시 `x-api-key` HTTP 헤더로 전송하며, API 키 값은 어떤 로그에도 출력하지 않는다.
  - `DOI:` 우선, 없으면 `ARXIV:` 접두어로 배치 조회하고 응답 배열 내 `null` 원소 및 오류(`429`/`5xx`/타임아웃) 시 해당 청크를 안전하게 스킵한다.
  - `citationCount`와 `influentialCitationCount`는 기존 값과 S2 값 중 최댓값(`Math.max`)을 유지해 역행을 방지한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** `PaperEnrichmentPort` 구현 Strategy Adapter (`DblpEnrichmentAdapter`, `EuropePmcEnrichmentAdapter`와 동일 계약).
- **선택 이유:** `IngestSeedCorpusHandler` 코어 수정 없이 빈 등록만으로 `S2_API_KEY` 연동을 활성화(OCP)하고, `Bulkhead(1)` + `CircuitBreaker` + 중앙 Redis Lua Rate Limiter(기본 `1100ms` 간격)로 1 RPS 제한과 장애 격리를 보장한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-ING-APP-001`(`IngestSeedCorpusHandler`)이 수집 배치에 대해 `PaperEnrichmentPort` 목록을 순차 적용할 때 자동 호출된다.
- 공통 `User-Agent`는 `CL-SHR-CFG-003`(`CiteLensRuntimeProperties.Academic.resolvePoliteUserAgent()`)에서 공급한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `/paper/batch` 요청 필드에 거대한 필드(`abstract`, `references`)를 무분별하게 추가하면 10 MB 응답 상한에 걸릴 수 있으므로 필요한 경량 필드만 유지한다.
- 수정 전 `query_index.py --impact CL-ING-AOU-011`로 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: API 전수 조사 결함(`API-02`: 미연동 `S2_API_KEY`) 해소를 위해 최초 작성 (`FR-102, FR-301, FR-501, NFR-03, NFR-05`)
- `2026-12-28`: CP1 감사 수정 (`F-05`, `F-21`) — `IngestionConfig` 공유 S2 `CircuitBreaker`/`Bulkhead` 주입 및 Rate Limit 외부 분리, `baseUrl` 후행 슬래시 정규화

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-011`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/external/SemanticScholarEnrichmentAdapter.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/SemanticScholarEnrichmentAdapter.java) (`178줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-102`, `FR-301`, `FR-501`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-POU-003`](CL-ING-POU-003.md) — Hub-and-Spoke 분야별·신뢰성 보강(Enrichment) 어댑터 전략 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-004`](CL-ING-POU-004.md) — 외부 학술 API 중앙 토큰 버킷 Rate Limiter 포트 (`ingestion/port-out`, `code_import`)
- [`CL-PPR-DOM-003`](../paper/CL-PPR-DOM-003.md) — 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
<!-- AUTO-INDEX:END -->
