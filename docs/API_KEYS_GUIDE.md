# CiteLens API 키 발급 가이드 & Google AI Pro 요금제 최대 활용 전략

> **보안 원칙:** 발급받은 실제 API 키·토큰·이메일 비밀번호는 **절대 Git 저장소나 Markdown 문서에 붙여넣지 말고**, 로컬 전용 `.env` 파일(`.gitignore` 제외 완료)에만 입력합니다.

---

## 1. 필요한 API 키 한눈에 보기

| 환경변수 | 서비스 | 필수 여부 / 도입 시점 | 비용 / 기본 무료 한도 | CiteLens 사용처 |
| --- | --- | --- | --- | --- |
| `GEMINI_API_KEY` | **Google Gemini API** (Google AI Studio) | **필수** (`v1.0`~) | 무료 티어(Flash 계열) / **Google AI Pro 월 \$10 크레딧** 연동 가능 | `FR-201` 필터 프리셋 추천, `FR-401`/`FR-402` 5축 저자 관점 추출 |
| `OPENALEX_API_KEY`<br>`OPENALEX_MAILTO` | **OpenAlex API** | **필수** (`v1.0`~) | 무료 키 **일 \$1.00 크레딧** 자동 리필 (키 미사용 시 IP 공유 \$0.10) | `FR-102` 논문 메타데이터·연도별 피인용·OA PDF URL |
| `S2_API_KEY` | **Semantic Scholar Graph API** | **권장/필수급** (`v1.0`~) | 무료 키 신청 시 안정적 **1 RPS** (`/paper/batch` 최대 500건) | `FR-102`, `FR-301` `isInfluential`·인용 의도·참고문헌 배치 |
| `ARXIV_USER_AGENT` | **arXiv API** | **키 불필요** (`v1.0`~) | 무료 (연락처 표기 + **3초당 1요청·단일 연결** 정책 준수) | `FR-102` 프리프린트 식별자·최신 버전 메타데이터 |
| Google Cloud (`gcloud`) | **Cloud Run / Cloud SQL / Artifact Registry** | 선택 (`v2.0` 배포) | Google AI Pro 월 \$10 Google Cloud 크레딧 연계 가능 | `v2.0` 서버리스 배포·스파이크 확장성 검증 |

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
| **`v1.0` 기능 프로토타입** | **AI Studio 무료 티어** | 비용 \$0, Flash 계열 Structured Outputs 지원. 단, **프로젝트 단위** RPM(약 5~15)·RPD(약 100~1,500) 제한(키를 여러 개 만들어도 한도 합산 불가)과 **입력 데이터 학습 활용 가능 정책**이 있으므로 **공개 Open Access 논문 테스트에만 사용** |
| **`v1.1`~`v2.0` 대량 추출·부하 검증** | **Paid Tier 1 + AI Pro 월 \$10 크레딧** | 높은 RPM/TPM으로 `429` 방지, **입력 데이터 미학습(프라이빗 보장)**, `.env` 월 예산 하드캡(`GEMINI_MONTHLY_BUDGET_HARD_CAP_USD=9.50`)으로 추가 과금 원천 차단 |

### 2.3 CiteLens 아키텍처 연계 4대 비용 절감 기법
1. **역할별 모델 라우팅 & `thinking_level` 제어 (`.env` 외부화):**
   - `FR-201` 실시간 필터 프리셋 추천(`2s` 타임아웃): **`GEMINI_FILTER_MODEL=gemini-3.5-flash-lite`** (`4K RPM / 4M TPM / 150K RPD`, `$0.30 / $2.50` per 1M) + **`GEMINI_FILTER_THINKING_LEVEL=minimal`**
   - `FR-401`/`FR-402` 비동기 5축 본문 관점 추출: **`GEMINI_LENS_MODEL=gemini-helium`** (`1K RPM / 2M TPM / 10K RPD`, `$1.50 / $7.50`, Implicit Cache `$0.075`, Batch 50% `$0.75 / $3.75`) + **`GEMINI_LENS_THINKING_LEVEL=low`** (`gemini-helium` 기본값이 `high`이므로 `low`/`medium` 명시로 사고 토큰 과소비 방지)
   - *포트폴리오 실험(`EXP-05`):* 골든 샘플 20편에서 `gemini-3.5-flash-lite` vs `gemini-helium`의 `EvidenceVerifier` 원문 검증 통과율과 토큰 단가를 A/B 실측해 라우팅 근거를 증명합니다.
   - *참고:* 모델 세대 교체에 대비해 코드에 모델명을 하드코딩하지 않고 `.env`와 `paper_lenses.model_name`에 함께 기록합니다.
2. **Gemini Structured Outputs 네이티브 강제 (`responseJsonSchema`):**
   - `generationConfig.responseMimeType = "application/json"`과 `generationConfig.responseJsonSchema`에 [filter-assist-v1.0.json](../backend/src/main/resources/prompts/filter-assist-v1.0.json) · [lens-v1.0.json](../backend/src/main/resources/prompts/lens-v1.0.json)의 표준 JSON Schema(`$defs`/`$ref` 지원)를 그대로 전달해 파싱 실패율을 최소화합니다.
3. **Gemini Batch API (토큰 단가 50% 할인):**
   - `v1.2` 시드 코퍼스 2,000편+ 사전 분석처럼 즉시 응답이 불필요한 비동기 작업(`EXP-05`)에는 Batch API(`GEMINI_USE_BATCH_API=true`)를 적용해 표준 입·출력 토큰 단가 대비 **50% 절감**합니다.
4. **Context Caching (반복 입력 비용 절감):**
   - 반복 전송되는 시스템 프롬프트나, `EvidenceVerifier` 검증 실패 시 동일 논문 본문 문장 맵을 1회 재추출할 때 Context Caching을 적용해 캐시된 입력 토큰 비용을 대폭 낮춥니다.

### 2.4 개발 생산성 병행 활용
- 코딩·리팩토링·인덱싱·테스트 자동화는 **Antigravity**에서 진행합니다.
- `FR-402` **골든 샘플 20편 수동 품질 검수** 및 `lens-v1.0` → `v1.1` 프롬프트 A/B 비교 실험은 **Google AI Studio Playground**와 **Gemini 앱**에서 병행하면 API 토큰을 아끼면서 빠르게 튜닝할 수 있습니다.

---

## 3. API별 발급 방법 및 동작 확인 명령어

### 3.1 Google Gemini API (`GEMINI_API_KEY`)
1. [Google AI Studio](https://aistudio.google.com/) 접속 및 로그인
2. 좌측 메뉴 **`Get API key`** → **`Create API key`** 클릭 (신규 프로젝트 생성 또는 기존 프로젝트 선택)
3. 발급된 키를 `.env`의 `GEMINI_API_KEY=` 뒤에 복사
4. *(Google AI Pro 크레딧 사용 시)* 좌측 **`Claim monthly credits`**로 월 \$10 크레딧 연결 완료
5. **연결 테스트 (`x-goog-api-key` 헤더 사용 — URL 쿼리 노출 방지):**
   ```bash
   # 사용 가능한 최신 모델 목록과 키 유효성 동시 확인
   curl -sS -H "x-goog-api-key: <YOUR_GEMINI_API_KEY>" \
     "https://generativelanguage.googleapis.com/v1beta/models" | head -n 40
   ```
   - `.env`의 `GEMINI_FILTER_MODEL` / `GEMINI_LENS_MODEL`이 위 응답 목록에 존재하는지 확인하세요(구세대 모델 종료 시 최신 안정 별칭으로 즉시 교체).

---

### 3.2 OpenAlex API (`OPENALEX_API_KEY`, `OPENALEX_MAILTO`)
1. [OpenAlex](https://openalex.org/) 접속 → 무료 계정 가입 (신용카드 불필요)
2. 계정 설정(`Settings` → API Key)에서 무료 **`OPENALEX_API_KEY`** 발급
   - 무료 키는 **매일 \$1.00 크레딧**이 24시간 주기로 리필됩니다.
   - *주의:* 신규 계정의 첫 \$1.00은 스로틀 방지를 위해 5분당 \$0.10씩 점진 지급될 수 있습니다.
3. `.env`에 `OPENALEX_API_KEY=`와 본인 이메일 `OPENALEX_MAILTO=` 입력
4. **엔드포인트별 대략적 단가 (1,000 호출 기준):**
   | 호출 유형 | 1,000건당 비용 | CiteLens 활용 지침 |
   | --- | --- | --- |
   | 단건 ID/DOI 조회 | **\$0.00 (무료)** | 개별 보정 시에만 사용 |
   | List + Filter (`openalex_id:W1\|W2\|...`) | **\$0.10** | **기본 채택 (50건 Batch Coalescing)** |
   | Full-text Search / Semantic Search | **\$1.00** | 꼭 필요할 때만 제한 사용 |
   | Content PDF 다운로드 | **\$10.00** | 미사용 (arXiv/OA 원문 직접 링크 우선) |
   - CiteLens Redis 예산 가드는 일 누적 **\$0.80 경고(`WARN`)**, **\$0.95 하드캡 즉시 차단**으로 안전 마진을 둡니다([ADR-004](adr/004-short-lock-lease-and-budget-guard.md)).
5. **연결 테스트:**
   ```bash
   curl -sS "https://api.openalex.org/works?filter=publication_year:2024&per-page=1&api_key=<YOUR_OPENALEX_API_KEY>&mailto=<YOUR_EMAIL>" | head -c 400
   ```

---

### 3.3 Semantic Scholar Graph API (`S2_API_KEY`)
1. [Semantic Scholar API 신청 페이지](https://www.semanticscholar.org/product/api#api-key-form) 접속
2. 프로젝트 용도(`Academic research / personal portfolio project - CiteLens citation dependency analysis`)를 간략히 작성해 제출
3. 승인 이메일로 받은 키를 `.env`의 `S2_API_KEY=`에 입력
   - *발급 전 임시:* 승인 대기 중에는 `S2_API_KEY=`를 비워 두고 **`OpenAlex` + `arXiv`만으로 `v1.0` 전체 구현·적재를 진행**합니다(`ADR-002` ACL 덕분에 추후 키를 `.env`에 추가하기만 하면 `is_influential`/`intent_type` 보강 어댑터가 활성화되며, `429`/장애 검증은 `WireMock`으로 수행).
4. **Batch 엔드포인트 연결 테스트 (최대 500편 일괄 조회 → 1 RPS 효율 극대화):**
   ```bash
   curl -sS -X POST "https://api.semanticscholar.org/graph/v1/paper/batch?fields=title,year,citationCount,influentialCitationCount" \
     -H "x-api-key: <YOUR_S2_API_KEY>" \
     -H "Content-Type: application/json" \
     -d '{"ids": ["ARXIV:1706.03762", "ARXIV:2005.11401"]}'
   ```

---

### 3.4 arXiv API (`ARXIV_USER_AGENT` — 키 발급 불필요)
- 별도 API 키가 필요 없습니다.
- `.env`의 `ARXIV_USER_AGENT=CiteLens/0.1 (mailto:your-email@example.com)`에 본인 연락처 이메일만 기입합니다.
- **정책 준수:** 최소 **3초당 1요청 + 동시 연결 1개**(`Redis Lua 3,100ms` + Resilience4j `Bulkhead(1)`).
- **연결 테스트:**
  ```bash
  curl -sS -A "CiteLens/0.1 (mailto:<YOUR_EMAIL>)" \
    "https://export.arxiv.org/api/query?id_list=1706.03762" | head -n 25
  ```

---

### 3.5 Google Cloud (`v2.0` 배포 단계 — 선택)
- `Phase 0`~`v1.2` 로컬 개발 및 벤치마크 단계에서는 불필요합니다.
- `v2.0` Cloud Run + Cloud SQL 배포 시점에 [Google Cloud Console](https://console.cloud.google.com/)에서 프로젝트를 준비하고, Google AI Pro 월 \$10 크레딧 및 예산 알림(Budget Alert)을 설정합니다.

---

## 4. `.env` 보안 자가 점검 체크리스트

- [ ] `cp .env.example .env`로 로컬 파일 생성 후 키 입력 완료
- [ ] `git status`에 `.env`가 절대 표시되지 않음(`.gitignore` 등록 확인)
- [ ] Gemini 호출 시 URL 쿼리(`?key=...`) 대신 **`x-goog-api-key` 헤더** 사용
- [ ] 코드·`docs/devlog/`·`docs/benchmarks/`·스크린샷에 키 원문 미포함
- [ ] 키 유출 의심 시 각 콘솔(AI Studio / OpenAlex / S2)에서 **즉시 폐기(Revoke) 후 재발급**
