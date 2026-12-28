---
id: CL-SHR-CFG-003
feature: shared
layer: config
file: backend/src/main/java/com/citelens/shared/config/CiteLensRuntimeProperties.java
reqs: [INFRA, NFR-03, NFR-06]
pattern: ConfigPropertiesRecord
---

# CL-SHR-CFG-003 — `CiteLensRuntimeProperties`

## 1. 책임과 비책임 경계
- **책임:** `application.yml`의 `citelens.*`(Gemini 모델/`thinking_level`/임베딩/월 예산, `prompt_version`, Dry-Run 타임아웃, OpenAlex/S2/arXiv/DBLP/Europe PMC 설정 및 공통 `User-Agent` 폴백 해석, GROBID, 비동기 작업 설정)를 불변 `record`로 바인딩한다.
- **비책임:** 시크릿 검증·외부 HTTP 호출 로직.

## 2. 공개 계약 및 불변식
- `@ConfigurationProperties(prefix = "citelens")` — 가변 setter 없이 생성자 바인딩만 사용.
- `Gemini`는 `embeddingModel`, `embeddingDimensions` 필드를 포함한다.
- `SemanticScholar`는 `enabled`, `baseUrl`, `apiKey`, `minIntervalMs` 필드를 포함한다.
- `Academic.resolvePoliteUserAgent()`는 `arxiv.userAgent` → `CiteLens/0.1 (mailto:<openalex.mailto>)` → `CiteLens/0.1` 순으로 비공백 `User-Agent` 헤더 값을 반환한다.

## 3. 적용 OOP 패턴 및 선택 근거
- 중첩 불변 `record` 구조로 Lombok `@Data`/`@Setter` 금지 규칙을 준수하고 설정 변경 부작용을 원천 차단한다.

## 4. 연관 컴포넌트 상호작용
- `CL-SHR-AIN-002`(`SystemMetaController`)가 런타임 메타 조회 시 사용한다.

## 5. 수정 시 에이전트 주의사항
- 필드 추가 시 `application.yml`과 `.env.example`을 동시에 갱신하며 API 키를 로그/응답에 절대 노출하지 않는다.

## 6. 변경 이력
- `2026-12-24`: API 전수 조사 반영 — `Gemini` 임베딩 설정, `SemanticScholar` `enabled`/`minIntervalMs`, `Academic.resolvePoliteUserAgent()` 추가
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-CFG-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/config/CiteLensRuntimeProperties.java`](../../../../backend/src/main/java/com/citelens/shared/config/CiteLensRuntimeProperties.java) (`89줄`, `java`)
- **Bounded Context / Layer:** `shared` / `config`
- **요구사항:** `INFRA`, `NFR-03`, `NFR-06`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-001`](../filterassist/CL-FLT-AOU-001.md) — Gemini generateContent(flash-lite, thinkingLevel=minimal, CircuitBreaker) 프리셋 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — statement_timeout·LIMIT 1001 상한 집계·부분 인덱스·제외 논문 건수 Dry-Run 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-APP-001`](../filterassist/CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)
- [`CL-ING-AIN-002`](../ingestion/CL-ING-AIN-002.md) — seed-60-papers.json 또는 사용자 지정 arXiv ID 수동 적재 트리거 REST 컨트롤러 (`ingestion/adapter-in`)
- [`CL-ING-AOU-002`](../ingestion/CL-ING-AOU-002.md) — OpenAlex 파이프 배치 조회 및 SSRF/크기 상한/중앙 Rate Limit·예산 가드 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-003`](../ingestion/CL-ING-AOU-003.md) — arXiv Atom XML 조회 어댑터(SSRF 안전 클라이언트·5MB 상한·중앙 Rate Limiter 3.1초·Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-009`](../ingestion/CL-ING-AOU-009.md) — DBLP CS/AI Spoke 보강 어댑터(DOI 조회·DBLP 별칭·워크숍 분리·CircuitBreaker/Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-010`](../ingestion/CL-ING-AOU-010.md) — Europe PMC BIOMED_HEALTH Spoke 플러그인(PMID/PMCID·MeSH·출판유형·OA JATS 보강) (`ingestion/adapter-out`)
- [`CL-ING-AOU-011`](../ingestion/CL-ING-AOU-011.md) — Semantic Scholar Batch API(x-api-key·1 RPS Lua·Bulkhead·CircuitBreaker) 영향력 인용·OA PDF 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-013`](../ingestion/CL-ING-AOU-013.md) — Semantic Scholar /references·/citations 인용 문맥 조회 어댑터(공유 CB/Bulkhead·외부 RateLimit) (`ingestion/adapter-out`)
- [`CL-ING-CFG-001`](../ingestion/CL-ING-CFG-001.md) — 학술 API RestClient, 공유 S2 CircuitBreaker/Bulkhead, 일일 예산 추적기 및 seed-60-papers.json 빈 등록 (`ingestion/config`)
- [`CL-JOB-APP-001`](../analysisjob/CL-JOB-APP-001.md) — 동료심사 검증·Short-Lock·DB Unique·Transactional Outbox 원자 등록 핸들러 (`analysisjob/application`)
- [`CL-JOB-APP-003`](../analysisjob/CL-JOB-APP-003.md) — Lease 회수·SKIP LOCKED 소비·트랜잭션 외 본문 분석 실행·Fencing 확정 핸들러 (`analysisjob/application`)
- [`CL-LNS-AOU-002`](../lens/CL-LNS-AOU-002.md) — Gemini generateContent(x-goog-api-key, responseJsonSchema, 단일 축 재시도) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-003`](../lens/CL-LNS-AOU-003.md) — OA PDF 인메모리 조회·GROBID TEI XML 파싱(XXE 방어·CircuitBreaker·Bulkhead) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-004`](../lens/CL-LNS-AOU-004.md) — Europe PMC OA JATS Full-Text XML 파싱(XXE 방어·CircuitBreaker) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-006`](../lens/CL-LNS-AOU-006.md) — Gemini 기반 Diff Lens 종합 어댑터(월간 예산 가드·응답 1MB 상한·CircuitBreaker) (`lens/adapter-out`)
- [`CL-LNS-AOU-008`](../lens/CL-LNS-AOU-008.md) — Gemini 저자 관점 진화 궤적 어댑터(월간 예산 가드·10K자 상한·응답 1MB 상한·CircuitBreaker) (`lens/adapter-out`)
- [`CL-LNS-AOU-010`](../lens/CL-LNS-AOU-010.md) — Redis Lua 원자 월간 Gemini 예산 가드(citelens:budget:gemini:{yyyyMM}, 장애 시 인메모리 폴백) (`lens/adapter-out`)
- [`CL-LNS-APP-002`](../lens/CL-LNS-APP-002.md) — 멱등 확인·외부 LLM 호출·원문 검증(트랜잭션 분리) 기반 초록 관점 추출 핸들러 (`lens/application`)
- [`CL-PPR-AIN-003`](../paper/CL-PPR-AIN-003.md) — 미생성 논문 pgvector 임베딩 배치 백필 수동 트리거 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-AIN-004`](../paper/CL-PPR-AIN-004.md) — 패싯·인용 허브 Materialized View 무중단 리프레시 수동 트리거 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-AOU-002`](../paper/CL-PPR-AOU-002.md) — Gemini Embedding 2(embedContent·768d MRL·CircuitBreaker·폴백) 임베딩 어댑터 (`paper/adapter-out`)
- [`CL-PPR-APP-002`](../paper/CL-PPR-APP-002.md) — 트랜잭션 외부에서 Gemini Embedding 2로 미생성 논문 벡터를 백필·저장하는 핸들러 (`paper/application`)
- [`CL-PPR-APP-004`](../paper/CL-PPR-APP-004.md) — 트랜잭션 외부에서 단일 논문 pgvector 임베딩을 생성·저장하는 핸들러 (`paper/application`)
- [`CL-SHR-AIN-002`](CL-SHR-AIN-002.md) — 런타임 LLM·프롬프트 버전 메타 정보 조회 REST 컨트롤러 (`shared/adapter-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/lens/LensDistributedGuardsIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/lens/LensDistributedGuardsIntegrationTest.java)
- [`backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java`](../../../../backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java)
<!-- AUTO-INDEX:END -->
