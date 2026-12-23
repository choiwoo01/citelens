# 2026-12-24 (01) — 외부 API 키 전수 조사 · `S2_API_KEY` 연동 · 공통 `User-Agent` 표준화

- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 마일스톤:** `Stage D (v2.0)` 클라우드 패키징 직전 API 전수 감사
- **관련 요구사항:** `FR-102`, `FR-301`, `FR-402`, `FR-501`, `NFR-03`, `NFR-05`, `NFR-06`

---

## 1. 작업 목표
- `Stage D (v2.0)` Cloud Run 패키징에 들어가기 전, `Stage A~C` 동안 늘어난 **모든 외부 학술/LLM/파싱 소스 11종**의 API 키·엔드포인트 연결 상태를 전수 조사한다.
- 미연동(`S2_API_KEY`)·빈 파라미터 전송(`OpenAlex`)·식별 `User-Agent` 누락·`.env.example` 드리프트 결함(`API-01`~`API-07`)을 코드·테스트 수준에서 완전히 해소한다.
- [`docs/API_KEYS_GUIDE.md`](../API_KEYS_GUIDE.md)를 최신 11종 전수 매트릭스, 발급 절차, `curl` 검증 명령, Cloud Run Secret Manager 분류표로 업데이트한다.

---

## 2. 채팅 Q&A 및 의사결정 로그
- **사용자 요청:** *"클라우드 패키징 이전에 늘어난 논문 api키들을 잘 연결했는지와 전수 조사 그리고 필요한 api키를 발급받는 방법을 업데이트해줘."*
- **전수 조사 가설 → 관측 결과 (`API-01`~`API-07`):**
  1. **`API-01` (`OpenAlexBatchAdapter`):** `mailto={mailto}&api_key={key}`가 URL 템플릿에 고정되어 있어 값이 비어 있어도 빈 쿼리 파라미터가 전송되고, `User-Agent` 헤더가 빠져 있었다 → `UriComponentsBuilder.fromUriString(...)`로 비공백일 때만 추가하고 `.encode().build().toUri()` 결과 `URI`를 전달(파이프 `|` 이중 인코딩 방지) + 공통 `User-Agent` 부착.
  2. **`API-02` (`S2_API_KEY` 미연동):** `application.yml`과 `CiteLensRuntimeProperties.SemanticScholar`에 키가 정의돼 있으나 실제 호출 어댑터가 존재하지 않는 dead config였다 → `PaperEnrichmentPort` 전략 구현체 `SemanticScholarEnrichmentAdapter`(`CL-ING-AOU-011`)를 신규 구현해 `IngestSeedCorpusHandler` 코어 수정 없이 OCP로 연결(미설정/공백 시 HTTP `0회` 스킵, `x-api-key` 헤더, 100건 청크, Lua `1100ms`, `Bulkhead(1)`, `CircuitBreaker`).
  3. **`API-03` (DBLP / Europe PMC `User-Agent` 누락):** `DblpEnrichmentAdapter`, `EuropePmcEnrichmentAdapter`, `EuropePmcFullTextAdapter` 요청에 식별 `User-Agent`가 누락되어 있었다 → `Academic.resolvePoliteUserAgent()` 공통 부착.
  4. **`API-04` (`ArxivMetadataAdapter` 공백 폴백 부재):** `cfg.userAgent()`가 비어 있을 때의 안전한 폴백이 없었다 → `resolvePoliteUserAgent()`(`arxiv.userAgent` → `CiteLens/0.1 (mailto:<openalex.mailto>)` → `"CiteLens/0.1"`)로 통일.
  5. **`API-05` (`GrobidFullTextAdapter` OA PDF 다운로드 `User-Agent` 누락):** OA PDF 조회 시 식별 헤더가 없었다 → `resolvePoliteUserAgent()` 추가.
  6. **`API-06` (`.env.example` 환경변수 누락 및 OTLP 포트 불일치):** `application.yml`/`docker-compose.yml` 대비 13개 환경변수가 누락되어 있었고 `OTEL_EXPORTER_OTLP_ENDPOINT`가 `4317`(gRPC)으로 기재돼 `application.yml`(`4318/v1/traces` HTTP OTLP)과 불일치했다 → 1:1 완전 동기화 및 `4318/v1/traces` 수정.
  7. **`API-07` (`Stage D` 임베딩 설정 미선언):** `Gemini` record에 `embeddingModel`/`embeddingDimensions`가 아직 없었다 → `GEMINI_EMBEDDING_MODEL=gemini-embedding-2`, `GEMINI_EMBEDDING_DIMENSIONS=768` 선제 추가(기존 `GEMINI_API_KEY` 단일 키 공용).
- **보안 결정:** `.env` 파일은 일절 열람·수정·커밋하지 않으며, `SystemMetaResponse` 계약(`apiKey` 비노출)도 그대로 유지했다.

---

## 3. 구현 및 변경 내역
- **설정 및 환경변수:**
  - `backend/src/main/java/com/citelens/shared/config/CiteLensRuntimeProperties.java` (`CL-SHR-CFG-003`): `Gemini` 임베딩 2필드, `SemanticScholar(enabled, baseUrl, apiKey, minIntervalMs)`, `Academic.resolvePoliteUserAgent()` 추가
  - `backend/src/main/resources/application.yml`, `backend/src/test/resources/application-test.yml` (`s2.enabled: false`)
  - `.env.example`: 누락 13개 + 신규 S2/임베딩 변수 추가, `OTEL_EXPORTER_OTLP_ENDPOINT` 수정
- **외부 API 어댑터 수정 및 신규 구현:**
  - `backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexBatchAdapter.java` (`CL-ING-AOU-002`)
  - `backend/src/main/java/com/citelens/ingestion/adapter/out/external/ArxivMetadataAdapter.java` (`CL-ING-AOU-003`)
  - `backend/src/main/java/com/citelens/ingestion/adapter/out/external/DblpEnrichmentAdapter.java` (`CL-ING-AOU-009`)
  - `backend/src/main/java/com/citelens/ingestion/adapter/out/external/EuropePmcEnrichmentAdapter.java` (`CL-ING-AOU-010`)
  - `backend/src/main/java/com/citelens/lens/adapter/out/external/GrobidFullTextAdapter.java` (`CL-LNS-AOU-003`)
  - `backend/src/main/java/com/citelens/lens/adapter/out/external/EuropePmcFullTextAdapter.java` (`CL-LNS-AOU-004`)
  - **[신규]** `backend/src/main/java/com/citelens/ingestion/adapter/out/external/SemanticScholarEnrichmentAdapter.java` (`CL-ING-AOU-011`)
- **테스트:**
  - **[신규]** `backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java` (정상 보강 + `null` 원소 + `x-api-key`/`User-Agent` 검증, `429` 무중단 폴백, 빈 키 `0회` 스킵)
  - `IngestionAndExp06IntegrationTest.java` (OpenAlex 파라미터 유무·`User-Agent`), `RateLimiterAndDblpIntegrationTest.java`, `EuropePmcEnrichmentIntegrationTest.java`, `PaperIdUnitTest.java` (`resolvePoliteUserAgent()` 3단계 폴백)
- **문서 및 코드 맵:**
  - `docs/API_KEYS_GUIDE.md`: 11종 전수 매트릭스, Cloud Run Secret Manager 분류, `curl` 검증 명령, `.env` 동기화 체크리스트
  - `docs/code-map/modules/ingestion/CL-ING-AOU-011.md` 신규 생성, `CL-SHR-CFG-003.md` / `CL-ING-AOU-002.md` 갱신, 양방향 인덱스 동기화(`157` 컴포넌트)

---

## 4. 검증 및 수치 (상세 테스트 기록)
| 검증 항목 | 실행 명령어 | 결과 |
| --- | --- | --- |
| 환경변수 1:1 정합성 | `python3` regex diff (`application.yml` + `docker-compose.yml` vs `.env.example`) | **누락 `0건`** |
| 양방향 인덱싱 & 규칙 검증 | `index_codebase.py --sync && validate_code_rules.py --strict && index_codebase.py --check` | **`157/157` 통과, 드리프트 `0건`** |
| 클린 빌드 + 전체 테스트 | `JAVA_HOME=... ./backend/gradlew -p backend clean bootJar test --no-daemon` | **`BUILD SUCCESSFUL` (`31s`), 경고 `0건`, 단일 `app.jar` (`68,254,793 B`), `70/70` 통과 (`failures=0, errors=0, skipped=0`)** |
| 핵심 신규/보강 스위트 | `SemanticScholarEnrichmentIntegrationTest` (`3/3`), `IngestionAndExp06IntegrationTest` (`4/4`), `RateLimiterAndDblpIntegrationTest` (`2/2`), `EuropePmcEnrichmentIntegrationTest` (`1/1`), `PaperIdUnitTest` (`5/5`), `ArchitectureFitnessTest` (`10/10`) | **전체 통과** |

- **성능 벤치마크:** 이번 턴은 외부 API 연결 전수 감사 및 정합성 보강 작업이므로 기존 `EXP-01`~`EXP-06` 수치는 변경되지 않았으며, `EXP-04`/`EXP-07`은 다음 단계(`Stage D`)에서 측정 예정.

---

## 5. 다음 작업 (Next Step)
- [ ] 사용자가 로컬 `.env`에 추가된 항목(`S2_*`, `DBLP_*`, `EUROPE_PMC_*`, `GEMINI_EMBEDDING_*`, `GROBID_ENABLED`, `ANALYSIS_JOB_*`, `OTEL_EXPORTER_OTLP_ENDPOINT`) 동기화 확인
- [ ] 사용자 승인 후 `Stage D (v2.0)` 착수 (`pgvector` + `Gemini Embedding 2` RRF `EXP-07`, Docker Compose `api` 서비스 + Cloud Run 매니페스트 + `ADR-009`, `k6` 동시성/콜드스타트 `EXP-04`, 최종 Zero-Trust 감사)
