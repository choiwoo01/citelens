# 2026-12-24 (04) — 로컬 UI 라이브 테스트 에러 5건 분석·해결 (React Flow `#004` · Lens `404` UX · Gemini `402` 전파 · OTLP 기동 크래시 · DBLP HTML 내성)

- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 마일스톤:** `v2.0` 로컬 실데이터 UI 라이브 테스트 안정화 (`/goal`)
- **관련 요구사항:** `FR-102`, `FR-301`, `FR-401`, `FR-402`, `FR-501`, `FR-502`, `NFR-05`, `NFR-06`

---

## 1. 작업 목표
- 실제 AI 논문 10편 적재 후 `http://localhost:5173` 라이브 UI에서 보고된 3건의 오류와 서버 라이브 로그에서 추가 발견한 2건의 운영 결함을 원인 분석부터 회귀 테스트·라이브 재기동까지 일괄 해결한다.
  1. `GET /api/v1/papers/4/lens` → `404 (Not Found)`를 빨간 오류(`role="alert"`)로 노출
  2. `POST /api/v1/papers/4/lens/jobs` → `502 (Bad Gateway)` 및 비동기 작업 `FAILED (EXTERNAL_LLM_ERROR)` 원인 불투명
  3. `[React Flow]: The parent container needs a width and a height to render the graph. (#004)`
  4. 서버 로그 내 Spring Boot 3.3.6 OTLP 미설정 시 `Connection refused` 스팸 및 `endpoint: ""` 기동 크래시
  5. 실데이터 적재 중 DBLP 비-JSON(`text/html`) 응답에 의한 `UnknownContentTypeException`

---

## 2. 채팅 Q&A 및 의사결정 로그
- **사용자 보고:** 브라우저 콘솔 에러(`404`, `502`, React Flow `#004`)와 `작업 FAILED (retry 2) — EXTERNAL_LLM_ERROR` 상태를 전달하며 분석·해결 요청(`/goal`).
- **원인 규명 (가설 → 관측 → 결론):**
  - **Gemini `502` / `EXTERNAL_LLM_ERROR`:** 사용자 API 키로 `/v1beta/models` 조회는 정상 성공했으나(키 유효, 모델 존재 확인), 9개 모델(`gemini-helium`, `gemini-3.5-flash-lite`, `gemini-3.1-flash-lite`, `gemini-3.6-flash`, `gemini-3.8-flash`, `gemini-2.5-flash`, `gemini-2.5-flash-lite`, `gemma-4-31b-it`, `gemini-embedding-2`) 프로브 결과 모두 **`HTTP 402 Payment Required` (`Your prepayment credits are depleted`)** 반환 확인. `filter-assist`는 `RuleBasedPresetFallback`(`degradedMode: true`)으로 우회되나, `Lens`는 `ADR-005`(근거 환각 금지) 원칙상 가짜 결과를 만들 수 없으므로 실제 오류 원인(`402`/Billing 안내)을 투명하게 노출하고 로그(`model`, `status`)에 남기기로 결정.
  - **Spring Boot 3.3.6 OTLP 기동 크래시:** 1차 수정에서 `management.otlp.tracing.endpoint: ""`로 비웠으나 `citelens-api`가 `IllegalArgumentException: Invalid endpoint, must start with http:// or https://:`로 종료됨. `javap` 바이트코드 검증 결과, Boot 3.3.6에는 `export.enabled`가 없으며 `OtlpTracingConfigurations$ConnectionDetails`의 `@ConditionalOnProperty(prefix="management.otlp.tracing", name="endpoint")`와 `OnPropertyCondition$Spec.isMatch`가 `!"false".equalsIgnoreCase(value)`로 평가하므로 빈 문자열 `""`도 매칭된다. 따라서 기본값을 **`false`**로 지정해 인프로세스 OpenTelemetry 추적(`traceId`)은 유지하면서 OTLP HTTP Exporter 빈만 안전하게 비활성화하기로 결정.
  - **DBLP HTML 응답:** 라이브 DOI 적재 시 `text/html` 응답에서 `RestClient` 자동 JSON 역직렬화가 `UnknownContentTypeException`을 발생시키므로 `Accept: application/json` 명시 + `String` 수신 + `{` 접두어 확인 후 `ObjectMapper`로 파싱해 비-JSON 응답을 무중단 스킵.
  - **React Flow `#004` & Lens `404`:** CSS Grid 컬럼 `2fr 1fr` 대신 `minmax(0, 2fr) minmax(0, 1fr)` 및 명시적 `width: '100%', height: 360, minWidth: 0, position: 'relative'` 적용, 빈 노드 가드 추가. Lens 초기 조회 `404`는 정상 미분석 상태로 취급해 중립 안내 문구 표시(`role="alert"` 미사용).

---

## 3. 구현 및 변경 내역
- **Backend — Gemini 오류 관측성·상세 전파:**
  - `GeminiLensAdapter.java` (`CL-LNS-AOU-002`): `RestClientResponseException` 발생 시 `model`/`status` WARN 로그(키 비노출) 및 `402`/`401`/`403`/`429` 한국어·영문 조치 안내 메시지 생성
  - `GeminiFilterAssistAdapter.java` (`CL-FLT-AOU-001`), `GeminiEmbeddingAdapter.java` (`CL-PPR-AOU-002`): `model`/`status` WARN 로그 추가
  - `ProcessOutboxBatchHandler.java` (`CL-JOB-APP-002`): `WARN` 로그에 `transition.errorDetail()` 포함
  - `JobStatusResponseDto.java` (`CL-JOB-AIN-001`), `AnalysisJobResponseDto.java` (`CL-LNS-AIN-002`), `docs/api/openapi.yaml`: 정제된 `lastErrorDetail` 필드 노출
- **Backend — DBLP 비-JSON 방어 & OTLP 비활성화 수정:**
  - `DblpEnrichmentAdapter.java` (`CL-ING-AOU-009`): `ObjectMapper` 주입, `Accept: application/json`, `String` 수신 후 `{` 접두어 검증
  - `application.yml`, `application-test.yml`, `.env.example`, `infra/cloudrun/service.yaml`, `docs/API_KEYS_GUIDE.md`: `OTEL_TRACING_ENDPOINT` 기본값을 `""` → **`false`**로 변경 및 가이드 동기화
- **Frontend — React Flow `#004` & Lens `404` UX:**
  - `DependencyTreePanel.tsx` (`CL-TRE-CMP-001`): `minmax(0, ...)` 그리드 및 래퍼 명시 크기(`width: '100%', height: 360, minWidth: 0, position: 'relative'`), 빈 노드 안내 가드
  - `lensTypes.ts` (`CL-LNS-MDL-001`), `usePaperLens.ts` (`CL-LNS-HOK-001`), `PaperLensPanel.tsx` (`CL-LNS-CMP-001`): 초기 `404` 시 `notYetAnalyzed` 중립 안내(`role="alert"` 제거), `FAILED`/`DLQ` 시 `lastErrorDetail` 병기, `@citelens-depends-on`에 `CL-SHR-API-001` 동기화
- **회귀 테스트 추가:**
  - `GeminiLensWireMockIntegrationTest.java` (`402 Payment Required` 전파 검증)
  - `RateLimiterAndDblpIntegrationTest.java` (`text/html` 비-JSON 응답 무중단 스킵 검증)
  - `PaperLensPanel.test.tsx` (초기 `404` 중립 안내 + `FAILED` `lastErrorDetail` 표시 검증)

---

## 4. 검증 및 수치
- **거버넌스 · 환경변수 정합성:**
  - `index_codebase.py --sync` · `validate_code_rules.py --strict` · `index_codebase.py --check`: **`170/170` 컴포넌트**, 드리프트/위반 `0건`
  - `.env.example` 대조(`application.yml` + `docker-compose.yml`): 사용 `63` / 정의 `64` / 누락 **`0건`**
- **Frontend (`Node v26.15.1`):**
  - `typecheck` · `eslint` · `vitest run` **`6 files / 13 passed` (`1.07s`)** · `vite build` (`dist/assets/index-IQLg8fpA.js 403.92 kB / gzip 132.41 kB`)
- **Backend (`Gradle 8.11.1`, `Testcontainers` PostgreSQL 16 + Redis 7):**
  - `./backend/gradlew -p backend clean bootJar test --no-daemon`: **`BUILD SUCCESSFUL` (`30s`)**, **`81/81 passed` (`failed=0, skipped=0, ArchUnit=10/10`)**
- **라이브 컨테이너 & E2E 스모크 (`citelens-api`, `postgres`, `redis`, Vite `5173`):**
  - `docker compose --profile app up -d --build --wait api`: **`Healthy` (`5.8s`)**, `Started CiteLensApplication in 3.948 seconds` (OTLP 크래시·`Connection refused` 스팸 **`0건`**)
  - `GET /actuator/health/readiness` → `{"status":"UP"}`
  - `GET /api/v1/papers/4/lens` → `404` RFC 7807 JSON + 유효 `traceId` (`735dbd0ce525a23bda8ab8fcb1acc41f`) 확인 (인프로세스 OTel 추적 정상)
  - `POST /api/v1/papers/4/lens/jobs` → `502` RFC 7807 JSON `detail: "Gemini API 402 Payment Required (gemini-helium): AI Studio 선불 크레딧 소진 또는 결제 미연결 상태입니다..."` (키 비노출, 서버 로그 `model=gemini-helium, status=402`)
  - `GET /api/v1/papers/4/dependency-tree?hops=3&maxNodes=30` → `200 OK` (`totalNodes: 2`)
  - `POST /api/v1/filter-assist/preview` (`{"question":"transformer attention paper"}`) → `200 OK` (`degradedMode: true`, `estimatedCount: 6`, 서버 로그 `model=gemini-3.5-flash-lite, status=402` → 규칙 폴백 작동)
  - `./scripts/ingest-seed.sh --domains llm_rag_agent --limit 10 --hops 0` → `papersProcessed=10, papersUpserted=10, edgesUpserted=14, elapsedMillis=8869`, DBLP **`UnknownContentTypeException` `0건`**
  - `http://localhost:5173/` 및 `/api/v1/system/meta` 프록시 `200 OK`

---

## 5. 다음 작업 (Next Step)
- [ ] 사용자가 Google AI Studio Billing에서 선불 크레딧 잔액 또는 Google AI Pro 크레딧 결제 연결 복구 후, 코드 변경/재배포 없이 `http://localhost:5173`에서 초록 빠른 분석·본문 근거 검증 분석 재테스트
- [ ] 로컬 `.env` 사용 시 `OTEL_TRACING_ENDPOINT=false`로 동기화 확인
