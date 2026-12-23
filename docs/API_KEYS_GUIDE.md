# CiteLens 외부 API 전수 조사 · 키 발급 가이드 & Google AI Pro 활용 전략

> **보안 원칙:** 발급받은 실제 API 키·토큰·이메일 비밀번호는 **절대 Git 저장소나 Markdown 문서에 붙여넣지 말고**, 로컬 전용 `.env` 파일(`.gitignore` 제외 완료) 또는 `Stage D` Cloud Run **Secret Manager**에만 입력합니다.

---

## 1. 전체 외부 API · 로컬 권위 사전 전수 조사 매트릭스 (11종)

`Stage C (v1.2)`까지 확장된 **모든 학술/LLM/파싱 소스 11종**의 코드 연결 상태, 키 필요 여부, 전송 방식 및 Rate Limit 제어 기준입니다.

### 1.1 API 키 필수 / 권장 (3종)
| # | 서비스 | 환경변수 | 전송 방식 / 보안 | 무료 한도 / 비용 | CiteLens 어댑터 (`@citelens-id`) & 연결 상태 |
| --- | --- | --- | --- | --- | --- |
| 1 | **Google Gemini API** (단일 키 1개로 3모델 공용) | `GEMINI_API_KEY`<br>`GEMINI_FILTER_MODEL`<br>`GEMINI_LENS_MODEL`<br>`GEMINI_EMBEDDING_MODEL`<br>`GEMINI_EMBEDDING_DIMENSIONS` | `x-goog-api-key` HTTP 헤더 (URL 쿼리 노출 금지) | 무료 티어 / **Google AI Pro 월 \$10 크레딧** 연동 가능 (`gemini-embedding-2`: `3K RPM / 1M TPM / 무제한 RPD`) | `CL-FLT-AOU-001` (`FR-201`), `CL-LNS-AOU-002` (`FR-401`/`402`), `Stage D` `EXP-07` 임베딩 예정 — **연결 완료** |
| 2 | **OpenAlex API** | `OPENALEX_API_KEY`<br>`OPENALEX_MAILTO` | 쿼리 파라미터 (`api_key`, `mailto` — **비공백일 때만 전송**) + 공통 `User-Agent` 헤더 | 무료 키 **일 \$1.00 크레딧** 자동 리필 (키 미사용 시 IP 공유 \$0.10) | `CL-ING-AOU-002` (`FR-102`, `FR-501`, 일 \$0.80 경고 / \$0.95 하드캡) — **수정·연결 완료** (`API-01`) |
| 3 | **Semantic Scholar Graph API** | `S2_ENABLED`<br>`S2_API_KEY`<br>`S2_MIN_INTERVAL_MS` | `x-api-key` HTTP 헤더 + 공통 `User-Agent` 헤더 (`POST /graph/v1/paper/batch`, 최대 100건 청크 / API 상한 500건·10 MB) | 무료 키 신청 시 **1 RPS** (미발급·공백 시 자동 skip, HTTP `0회`) | `CL-ING-AOU-011` (`FR-102`, `FR-301`, `FR-501`, Bulkhead 1 + CircuitBreaker + Lua `1100ms`) — **신규 구현·연결 완료** (`API-02`) |

### 1.2 키 불필요 — 무료 공개 API / 자체 컨테이너 (4종)
| # | 서비스 | 환경변수 | 식별 / Rate Limit 제어 | 무료 한도 / 정책 | CiteLens 어댑터 (`@citelens-id`) & 연결 상태 |
| --- | --- | --- | --- | --- | --- |
| 4 | **arXiv API** | `ARXIV_BASE_URL`<br>`ARXIV_USER_AGENT` | 공통 `User-Agent` (`resolvePoliteUserAgent()`) + Lua `3,100ms` + Bulkhead `1` | 무료 (연락처 표기 + 3초당 1요청·단일 연결) | `CL-ING-AOU-003` (`FR-102`, `FR-501`) — **폴백 보강·연결 완료** (`API-04`) |
| 5 | **DBLP API** (`CS_AI` Spoke) | `DBLP_ENRICHMENT_ENABLED`<br>`DBLP_BASE_URL`<br>`DBLP_MIN_INTERVAL_MS` | 키 불필요 + 공통 `User-Agent` 헤더 + Lua `1,500ms` + Bulkhead `1` + CircuitBreaker | 무료 (`429` + `Retry-After` 시 1~2초 이상 대기 권장, 대량 처리 시 `dblp.xml.gz` 권장) | `CL-ING-AOU-009` (`FR-102`, `FR-501`) — **`User-Agent` 추가·연결 완료** (`API-03`) |
| 6 | **Europe PMC REST & OA JATS API** (`BIOMED_HEALTH` Spoke + 본문 XML) | `EUROPE_PMC_ENABLED`<br>`EUROPE_PMC_BASE_URL`<br>`EUROPE_PMC_MIN_INTERVAL_MS` | 키 불필요 + 공통 `User-Agent` 헤더 + Lua `200ms` + Bulkhead `2` + CircuitBreaker (XXE 방어 적용) | 무료 (IP당 **10 RPS**, 일 한도 없음 — PubMed/NCBI 키 없이 PMID/PMCID/MeSH/OA JATS 대체) | `CL-ING-AOU-010`, `CL-LNS-AOU-004` (`FR-102`, `FR-402`) — **`User-Agent` 추가·연결 완료** (`API-03`) |
| 7 | **GROBID Sidecar** (자체 컨테이너 PDF→TEI XML) | `GROBID_ENABLED`<br>`GROBID_BASE_URL`<br>`GROBID_TIMEOUT_MS` | 키 불필요 (로컬/내부망 컨테이너 `lfoppiano/grobid:0.8.1`), OA PDF 다운로드 시 공통 `User-Agent` 헤더 + 15 MB 상한 + XXE 방어 | 오픈소스 무료 (`--profile grobid`) | `CL-LNS-AOU-003` (`FR-402`) — **`User-Agent` 추가·연결 완료** (`API-05`) |

### 1.3 키 불필요 — 무료 공개 로컬 권위 사전 CSV/JSON (3종)
| # | 로컬 권위 사전 | 리소스 파일 | 갱신 출처 (키 불필요) | CiteLens 어댑터 (`@citelens-id`) |
| --- | --- | --- | --- | --- |
| 8 | **Retraction Watch Database** | `backend/src/main/resources/data/retraction-watch-sample.csv` | Crossref GitLab 공개 CC0/무료 CSV (`retraction_watch.csv`) | `CL-ING-AOU-006` (`FR-102`, 철회 vs 우려 표명 구분) |
| 9 | **DOAJ Public Journal List** | `backend/src/main/resources/data/doaj-journals-sample.csv` | [DOAJ Public Data Dump](https://doaj.org/docs/public-data-dump/) (CC0 CSV) | `CL-ING-AOU-007` (`FR-102`, OA 동료심사 저널 검증) |
| 10 | **ICORE / Venue Dictionary** | `backend/src/main/resources/data/venue-dictionary.json` | [ICORE Conference Portal](https://portal.core.edu.au/conf-ranks/) | `CL-PPR-CFG-001` / `CL-PPR-DOM-005` (`FR-101`, `FR-102`) |

### 1.4 배포 인프라 (`Stage D` 선택, 1종)
| # | 서비스 | 인증 / 키 관리 | 용도 |
| --- | --- | --- | --- |
| 11 | **Google Cloud** (`gcloud` / Cloud Run / Artifact Registry / Secret Manager) | 로컬: `gcloud auth login` / Cloud Run: **Secret Manager `secretKeyRef`** (평문 env 금지) | `Stage D (v2.0)` 서버리스 배포 및 스파이크 확장성 검증 |

> **참고 (미연동·대체 완료 소스):**
> - **Crossref Polite Pool API:** 별도 키 불필요. 현재 OpenAlex `locations[]` + Retraction Watch CSV로 철회/출판본 검증을 대체 중이며, 추후 `PaperEnrichmentPort` 플러그인으로 추가 가능.
> - **NCBI PubMed E-utilities:** 별도 API 키(`NCBI_API_KEY`)를 발급받지 않아도 **Europe PMC REST API**(#6)가 `PMID`/`PMCID`/`MeSH`/OA JATS XML을 무료 10 RPS로 제공하므로 대체 완료.
> - **Unpaywall API:** 이메일 기반 공개 API. 현재 OpenAlex `open_access` 필드 + Semantic Scholar `openAccessPdf` 보강으로 대체 완료.

### 1.5 `Stage D` Cloud Run 배포 시 환경변수 vs Secret Manager 분류
| 구분 | 변수 목록 |
| --- | --- |
| **Secret Manager (`secretKeyRef` 필수)** | `GEMINI_API_KEY`, `OPENALEX_API_KEY`, `S2_API_KEY`, `SPRING_DATASOURCE_PASSWORD` |
| **일반 환경변수 (비민감 설정)** | `OPENALEX_MAILTO`, `ARXIV_USER_AGENT`, `S2_ENABLED`, `S2_MIN_INTERVAL_MS`, `DBLP_ENRICHMENT_ENABLED`, `DBLP_MIN_INTERVAL_MS`, `EUROPE_PMC_ENABLED`, `EUROPE_PMC_MIN_INTERVAL_MS`, `GEMINI_FILTER_MODEL`, `GEMINI_LENS_MODEL`, `GEMINI_EMBEDDING_MODEL`, `GEMINI_EMBEDDING_DIMENSIONS`, `GROBID_ENABLED`, `GROBID_BASE_URL`, `ANALYSIS_JOB_*`, `OTEL_*` |

---

## 2. Google AI Pro 요금제 100% 활용 전략

### 2.1 월 \$10 Google Cloud / Gemini API 크레딧 수령 및 연동
- **제공 혜택:** **Google AI Pro** 구독 계정은 매월 **\$10 USD** Google Cloud 크레딧을 제공하며, 미사용 크레딧은 **최대 12개월간 누적 이월**됩니다(패밀리 공유 시 대표 계정 관리자 기준).
- **연동 절차:**
  1. 구독 중인 Google 계정으로 [Google AI Studio](https://aistudio.google.com/)에 로그인합니다.
  2. 좌측 메뉴의 **"Claim monthly credits"**(또는 크레딧 수령 안내 배너)를 클릭합니다.
  3. 안내에 따라 Google Developer / Cloud 결제 프로필을 연결합니다(최초 활성화 시 Prepaid billing 최소 예치금 예: \$5 확인이 요구될 수 있음).
  4. 연결이 끝나면 월간 크레딧이 유료 Gemini API 키 사용량에서 자동 차감됩니다.

### 2.2 개발 단계별 2티어 운용 전략
| 단계 | 권장 티어 | 장점 및 주의사항 |
| --- | --- | --- |
| **`v1.0` 기능 프로토타입** | **AI Studio 무료 티어** | 비용 \$0, Flash 계열 Structured Outputs 지원. 단, **프로젝트 단위** RPM/RPD 제한 및 입력 데이터 학습 활용 가능 정책이 있으므로 **공개 Open Access 논문 테스트에만 사용** |
| **`v1.1`~`v2.0` 대량 추출·임베딩·부하 검증** | **Paid Tier 1 + AI Pro 월 \$10 크레딧** | 높은 RPM/TPM으로 `429` 방지, **입력 데이터 미학습(프라이빗 보장)**, `.env` 월 예산 하드캡(`GEMINI_MONTHLY_BUDGET_HARD_CAP_USD=9.50`)으로 추가 과금 원천 차단 |

### 2.3 CiteLens 아키텍처 연계 4대 비용 절감 기법
1. **역할별 모델 라우팅 & `thinking_level` 제어 (`.env` 외부화, 단일 `GEMINI_API_KEY` 공용):**
   - `FR-201` 실시간 필터 프리셋 추천(`2s` 타임아웃): `GEMINI_FILTER_MODEL=gemini-3.5-flash-lite` + `GEMINI_FILTER_THINKING_LEVEL=minimal`
   - `FR-401`/`FR-402` 비동기 5축 본문 관점 추출: `GEMINI_LENS_MODEL=gemini-helium` + `GEMINI_LENS_THINKING_LEVEL=low`
   - `Stage D (EXP-07)` 하이브리드 의미 검색 임베딩: `GEMINI_EMBEDDING_MODEL=gemini-embedding-2` + `GEMINI_EMBEDDING_DIMENSIONS=768` (`3K RPM / 1M TPM / 무제한 RPD`)
2. **Gemini Structured Outputs 네이티브 강제 (`responseJsonSchema`):**
   - [filter-assist-v1.0.json](../backend/src/main/resources/prompts/filter-assist-v1.0.json) · [lens-v1.0.json](../backend/src/main/resources/prompts/lens-v1.0.json)의 JSON Schema를 그대로 전달해 파싱 실패율 최소화.
3. **Gemini Batch API (토큰 단가 50% 할인):**
   - 즉시 응답이 불필요한 대규모 사전 분석 시 `GEMINI_USE_BATCH_API=true` 적용.
4. **Context Caching (반복 입력 비용 절감):**
   - 시스템 프롬프트 및 단일 축 재시도 시 동일 원문 컨텍스트 재사용.

---

## 3. 서비스별 발급 방법 및 `curl` 동작 확인 명령어

### 3.1 Google Gemini API (`GEMINI_API_KEY`) — 필터·관점·임베딩 단일 키 공용
1. [Google AI Studio](https://aistudio.google.com/) 접속 및 로그인
2. 좌측 메뉴 **`Get API key`** → **`Create API key`** 클릭
3. 발급된 키를 `.env`의 `GEMINI_API_KEY=` 뒤에 복사
4. *(Google AI Pro 크레딧 사용 시)* 좌측 **`Claim monthly credits`**로 월 \$10 크레딧 연결 완료
5. **연결 테스트 (`x-goog-api-key` 헤더 사용 — URL 쿼리 노출 방지):**
   ```bash
   # 1) 사용 가능한 모델 목록 및 키 유효성 확인
   curl -sS -H "x-goog-api-key: <YOUR_GEMINI_API_KEY>" \
     "https://generativelanguage.googleapis.com/v1beta/models" | head -n 40

   # 2) Stage D 임베딩(gemini-embedding-2, 768차원) 테스트
   curl -sS -X POST \
     "https://generativelanguage.googleapis.com/v1beta/models/gemini-embedding-2:embedContent" \
     -H "x-goog-api-key: <YOUR_GEMINI_API_KEY>" \
     -H "Content-Type: application/json" \
     -d '{"content":{"parts":[{"text":"retrieval augmented generation"}]},"outputDimensionality":768}' | head -c 300
   ```

### 3.2 OpenAlex API (`OPENALEX_API_KEY`, `OPENALEX_MAILTO`)
1. [OpenAlex](https://openalex.org/) 무료 가입 (신용카드 불필요)
2. `Settings` → API Key에서 무료 **`OPENALEX_API_KEY`** 발급 (일 **\$1.00 크레딧** 자동 리필; 신규 계정은 초기 5분당 \$0.10씩 점진 지급될 수 있음)
3. `.env`에 `OPENALEX_API_KEY=`와 본인 이메일 `OPENALEX_MAILTO=` 입력
   - *참고:* CiteLens(`CL-ING-AOU-002`)는 값이 비어 있으면 `api_key`/`mailto` 파라미터를 자동 생략하고 `User-Agent` 헤더를 항상 포함합니다.
4. **엔드포인트별 대략적 단가 (1,000 호출 기준):** 단건 조회 **\$0.00**, List+Filter **\$0.10** (CiteLens 기본 50건 배치), 키워드/의미 검색 **\$1.00**, PDF 다운로드 **\$10.00**(미사용).
5. **연결 테스트:**
   ```bash
   curl -sS -A "CiteLens/0.1 (mailto:<YOUR_EMAIL>)" \
     "https://api.openalex.org/works?filter=publication_year:2024&per-page=1&api_key=<YOUR_OPENALEX_API_KEY>&mailto=<YOUR_EMAIL>" | head -c 400
   ```

### 3.3 Semantic Scholar Graph API (`S2_API_KEY`)
1. [Semantic Scholar API 신청 페이지](https://www.semanticscholar.org/product/api#api-key-form) 접속
2. 프로젝트 용도(`Academic research / personal portfolio project - CiteLens citation dependency analysis`)를 간략히 작성해 제출
3. 승인 이메일로 받은 키를 `.env`의 `S2_API_KEY=`에 입력 (`S2_ENABLED=true`, `S2_MIN_INTERVAL_MS=1100`)
   - *미발급 시:* `S2_API_KEY=`를 비워 두면 `CL-ING-AOU-011`이 자동으로 요청 `0회`로 스킵합니다.
4. **Batch 엔드포인트 연결 테스트 (`x-api-key` 헤더, 최대 500건 / 응답 10 MB 상한):**
   ```bash
   curl -sS -X POST \
     "https://api.semanticscholar.org/graph/v1/paper/batch?fields=paperId,citationCount,influentialCitationCount,openAccessPdf" \
     -H "x-api-key: <YOUR_S2_API_KEY>" \
     -H "User-Agent: CiteLens/0.1 (mailto:<YOUR_EMAIL>)" \
     -H "Content-Type: application/json" \
     -d '{"ids": ["ARXIV:1706.03762", "ARXIV:2005.11401"]}'
   ```

### 3.4 arXiv API (`ARXIV_USER_AGENT` — 키 불필요)
- `.env`의 `ARXIV_USER_AGENT=CiteLens/0.1 (mailto:your-email@example.com)`에 본인 연락처만 입력합니다.
- 이 값은 `Academic.resolvePoliteUserAgent()`를 통해 arXiv뿐 아니라 **OpenAlex · DBLP · Europe PMC · GROBID OA PDF 요청의 공통 식별 `User-Agent`**로 재사용됩니다.
- **연결 테스트:**
  ```bash
  curl -sS -A "CiteLens/0.1 (mailto:<YOUR_EMAIL>)" \
    "https://export.arxiv.org/api/query?id_list=1706.03762" | head -n 25
  ```

### 3.5 DBLP API (키 불필요, `CS_AI` Spoke)
- 별도 키 발급 없이 기본 활성화(`DBLP_ENRICHMENT_ENABLED=true`, `DBLP_MIN_INTERVAL_MS=1500`).
- `429` 수신 시 `Retry-After` 존중 및 1~2초 이상 간격 권장(대규모 일괄 처리 시 `dblp.xml.gz` 덤프 사용).
- **연결 테스트:**
  ```bash
  curl -sS -A "CiteLens/0.1 (mailto:<YOUR_EMAIL>)" \
    "https://dblp.org/search/publ/api?q=10.1145/3292500.3330701&format=json&h=3" | head -c 400
  ```

### 3.6 Europe PMC REST & OA JATS Full-Text API (키 불필요, `BIOMED_HEALTH` Spoke + 본문 XML)
- 별도 키 발급 없이 IP당 **10 RPS** 무료 사용 가능(`EUROPE_PMC_ENABLED=true`, `EUROPE_PMC_MIN_INTERVAL_MS=200`).
- **연결 테스트:**
  ```bash
  # 1) DOI 기반 PMID/PMCID/MeSH 검색
  curl -sS -A "CiteLens/0.1 (mailto:<YOUR_EMAIL>)" \
    "https://www.ebi.ac.uk/europepmc/webservices/rest/search?query=DOI:%2210.1371/journal.pone.0000308%22&format=json&resultType=core" | head -c 400

  # 2) OA 논문 JATS Full-Text XML 조회 (예: PMC3257301)
  curl -sS -A "CiteLens/0.1 (mailto:<YOUR_EMAIL>)" \
    "https://www.ebi.ac.uk/europepmc/webservices/rest/PMC3257301/fullTextXML" | head -n 20
  ```

### 3.7 GROBID Sidecar (키 불필요, 자체 컨테이너)
- `--profile grobid`로 컨테이너 구동 시 `GROBID_BASE_URL=http://localhost:8070`에 연결됩니다(`GROBID_ENABLED=true`).
- **헬스 확인:**
  ```bash
  curl -sS "http://localhost:8070/api/isalive"
  ```

---

## 4. 로컬 `.env` 동기화 · 보안 점검 체크리스트

[`.env.example`](../.env.example)이 `application.yml` 및 `docker-compose.yml`과 **1:1로 동기화**되었습니다. 기존 로컬 `.env` 파일에 아래 항목이 있는지 직접 확인·추가해 주세요.

- [ ] **필수/권장 키:** `GEMINI_API_KEY`, `OPENALEX_API_KEY`, `OPENALEX_MAILTO`, `ARXIV_USER_AGENT`, *(승인 시)* `S2_API_KEY`
- [ ] **이번 전수 조사로 `.env.example`에 추가된 항목:**
  - `S2_ENABLED=true`, `S2_MIN_INTERVAL_MS=1100`
  - `DBLP_ENRICHMENT_ENABLED=true`, `DBLP_BASE_URL=https://dblp.org`, `DBLP_MIN_INTERVAL_MS=1500`
  - `EUROPE_PMC_ENABLED=true`, `EUROPE_PMC_BASE_URL=https://www.ebi.ac.uk/europepmc/webservices/rest`, `EUROPE_PMC_MIN_INTERVAL_MS=200`
  - `GEMINI_EMBEDDING_MODEL=gemini-embedding-2`, `GEMINI_EMBEDDING_DIMENSIONS=768`
  - `GROBID_ENABLED=true`
  - `ANALYSIS_JOB_POLLER_ENABLED=true`, `ANALYSIS_JOB_POLL_INTERVAL_MS=2000`, `ANALYSIS_JOB_LEASE_SECONDS=90`, `ANALYSIS_JOB_MAX_RETRIES=3`
  - `OTEL_TRACING_SAMPLING_PROBABILITY=1.0`, `OTEL_TRACING_ENDPOINT=false`
- [ ] **OTLP Collector 연동 시:** `OTEL_TRACING_ENDPOINT=http://localhost:4318/v1/traces` 입력 (Spring Boot 3.3.6에서는 빈 문자열 대신 `false`로 Exporter 비활성화, Collector 포트는 HTTP `4318`)
- [ ] **보안 점검:** `git status`에 `.env` 미노출, 키 원문 코드/문서/로그 미포함, 유출 의심 시 즉시 Revoke 후 재발급
