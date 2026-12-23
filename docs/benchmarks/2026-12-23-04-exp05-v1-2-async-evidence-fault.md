# CiteLens 벤치마크 리포트: `EXP-05` — 비동기 Outbox 분리 · 근거 검증 · 장애 주입 · 비용 추정

- **측정 일자:** `2026-12-23`
- **마일스톤:** `Stage C` (`v1.2` 완료, `FR-402`, `FR-502`, `BIOMED_HEALTH` Europe PMC Spoke)
- **연관 개발 일지:** [2026-12-23-07-stage-c-v1-2-outbox-evidence-biomed.md](../devlog/2026-12-23-07-stage-c-v1-2-outbox-evidence-biomed.md)
- **연관 ADR:** [ADR-003](../adr/003-outbox-async-author-lens-separation.md), [ADR-004](../adr/004-short-lock-lease-and-budget-guard.md), [ADR-005](../adr/005-sentence-anchor-evidence-verification.md), [ADR-007](../adr/007-hub-and-spoke-domain-enrichment-and-local-catalogs.md)

---

## 1. 실행 환경 고정 스펙

| 항목 | 측정 값 |
| --- | --- |
| 호스트 메모리 / Swap (`free -h`) | `Mem: 15Gi` (`available: 10Gi`) / **`Swap: 4.0Gi total, 0B used`** |
| DB / 캐시 | `Testcontainers` `postgres:16-alpine` (PostgreSQL `16.16`) + `redis:7-alpine` (Redis `7`) |
| 외부 API 장애 주입 | `WireMock 3.9.2` (Gemini `250ms` 지연/`429`, GROBID `504`, Europe PMC JATS XML) |
| 런타임 | `OpenJDK 21 LTS`, `Gradle 8.11.1`, `Spring Boot 3.3.6`, Docker Engine `29.10.2` |
| 패키징 산출물 | 단일 `app.jar` (`68,247,513 B`, `-plain.jar` 미생성) |

---

## 2. `EXP-05` — 동기 LLM 직결 vs Outbox/Short-Lock/Lease 비동기 분리 & 근거 검증

- **검증 클래스:**
  - `backend/src/test/java/com/citelens/analysisjob/AsyncLensAndExp05IntegrationTest.java`
  - `backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`
  - `backend/src/test/java/com/citelens/analysisjob/domain/AnalysisJobDomainUnitTest.java`
  - `backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java`

### Before → After 실측 결과

| 검증 항목 | Before (동기 직결 / 무검증 가정) | After (`v1.2` Outbox + Short-Lock + Lease + `EvidenceVerifier`) | 결과 / 개선 효과 |
| --- | --- | --- | --- |
| 분석 요청 API 응답 지연 (`250ms` LLM 지연 주입) | `sync_avg_ms = 265.49 ms` (`200 OK`, 스레드·대기 점유) | **`async_enqueue_p95_ms = 12.62 ms`** (`202 Accepted`, DB TX 즉시 종료) | **-95.2% (21.0× 빠른 응답)** |
| 동시 20스레드 동일 논문 요청 | 중복 LLM 호출·과금 위험 | `jobId` **1개** · `analysis_jobs` **1행** · `outbox_events` **1행** · Gemini 호출 **1회** | **중복 호출 `0건`** |
| 429 장애 주입 (연속 실패) | 요청 즉시 5xx 실패 전파 | `retry=1(10s) → 2(30s) → 3(90s)` → **`DLQ` 격리 (`EXTERNAL_LLM_ERROR`)** | 읽기/검색 가용성 유지 |
| 크래시 워커 만료 Lease (`locked_until < NOW()`) | 영구 `PROCESSING` 교착 | `recoverExpiredLeases` **`>= 1`** 자동 회수 후 `PARTIAL` 완료 | 자동 복구 검증 |
| GROBID `504` 타임아웃 | 전체 분석 실패 | 즉시 **`ABSTRACT_ONLY`** 강등 (`upgrade_pending=true`) | 서비스 연속성 보장 |
| PDF 합자·하이픈·인용괄호 노이즈 | 단순 `contains()` 오탐 탈락 | NFKC + `ﬁ/ﬂ` + `trans-\nformer` + `[12, 15]` 정규화 → **서버 원본 치환** | **검증률 `100%`** |
| 환각 인용구 (`LIMITATIONS`) | 허위 인용 노출 위험 | 단일 축 1회 재생성 후 **`OMITTED_UNVERIFIED`** 격리 | **환각 노출 `0건`** |
| 추정 토큰 비용 (`gemini-helium`) | 무제한 중복 호출 | `850 in / 240 out` 기준 **1,000요청당 `$0.8550`** (Batch 50% 시 `$0.4275`) | 월 `$10` 크레딧 범위 내 통제 |

### 핵심 로그 발췌 (실행 원문)
```text
[EXP-05] sync_avg_ms=265.49 | async_enqueue_p95_ms=12.62 | concurrent_20_dup=0 | tokens_in=850 tokens_out=240 | est_usd_per_1k=0.8550
WARN ProcessOutboxBatchHandler : Analysis job 029bac68-f57b-47ae-983e-13923070324d transitioned to FAILED (retry=1, err=EXTERNAL_LLM_ERROR DomainException)
WARN ProcessOutboxBatchHandler : Analysis job 029bac68-f57b-47ae-983e-13923070324d transitioned to FAILED (retry=2, err=EXTERNAL_LLM_ERROR DomainException)
WARN ProcessOutboxBatchHandler : Analysis job 029bac68-f57b-47ae-983e-13923070324d transitioned to FAILED (retry=3, err=EXTERNAL_LLM_ERROR DomainException)
WARN ProcessOutboxBatchHandler : Analysis job 029bac68-f57b-47ae-983e-13923070324d transitioned to DLQ (retry=3, err=EXTERNAL_LLM_ERROR DomainException)
WARN GrobidFullTextAdapter : GROBID fallback to abstract for paper=1: GatewayTimeout
```

---

## 3. 실DB 통합 검증 중 발견·수정한 결함 (Zero-Trust 효과)
1. **컬럼명 불일치 (`F-13`):** `JdbcPaperLensAdapter.findFullTextCandidate()`가 `paper_external_ids.id_value`를 참조해 실제 PostgreSQL 16 실행 시 `PROCESSING_ERROR` 발생 → 실제 `V1` 스키마 컬럼명 **`external_id`**로 수정.
2. **EvidenceVerifier 실효성 자가 검증:** JATS 본문 테스트 스텁이 초록 ID(`sec0_s01`)를 반환하자 `EvidenceVerifier`가 5개 축 전건을 `OMITTED_UNVERIFIED`로 정확히 격리함 → 스텁 ID를 본문 ID(`sec1_s01`)로 정렬 후 `FULL_TEXT_VERIFIED` + `sectionTitle="Discussion"` 검증 통과.

---

## 4. `BIOMED_HEALTH` OCP 확장 검증 (`ADR-007`)
- `EuropePmcEnrichmentAdapter` (`CL-ING-AOU-010`)를 `PaperEnrichmentPort` 구현체로 추가할 때 **기존 `ingestion` / `paper` / `dependencytree` 코어 코드 수정 `0줄`**을 유지했다.
- `supports(BIOMED_HEALTH)=true`, `supports(CS_AI)=false`, `PMID`/`PMCID` 별칭 병합, `MeSH`/`Clinical Trial` `topics` 추가, `Retracted Publication` → `RETRACTED` 재분류, `isOpenAccess=true` + `oaLicense=pmc-open` 보강 검증 완료.
