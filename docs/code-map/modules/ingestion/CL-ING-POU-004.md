---
id: CL-ING-POU-004
feature: ingestion
layer: port-out
file: backend/src/main/java/com/citelens/ingestion/application/port/out/ExternalRateLimiterPort.java
reqs: [FR-501, NFR-03]
pattern: RateLimiterPort
---

# CL-ING-POU-004 — `ExternalRateLimiterPort`

## 1. 책임과 비책임 경계
- **책임:** 외부 학술 API 소스별 토큰 버킷 획득 계약(`tryAcquire`, `acquireBlocking`)을 정의한다.
- **비책임:** Redis Lua 스크립트 실행 세부사항(`CL-ING-AOU-008` 담당).

## 2. 공개 계약 및 불변식
- `tryAcquire(sourceKey, capacity, refillIntervalMs)`, `acquireBlocking(..., maxWaitMs)`.

## 3. 적용 OOP 패턴 및 선택 근거
- 아웃바운드 포트로 Redis 장애 폴백과 테스트 대체를 단순화한다.

## 4. 연관 컴포넌트 상호작용
- `CL-ING-AOU-002`, `CL-ING-AOU-003`, `CL-ING-AOU-009`가 호출하고 `CL-ING-AOU-008`이 구현한다.

## 5. 수정 시 에이전트 주의사항
- `refillIntervalMs`는 외부 API 공식 정책 대비 안전 마진을 포함한다(예: arXiv `3,100ms`).

## 6. 변경 이력
- `2026-12-23`: Stage B (`FR-501`) 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-POU-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/port/out/ExternalRateLimiterPort.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/port/out/ExternalRateLimiterPort.java) (`17줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `port-out`
- **요구사항:** `FR-501`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-002`](CL-ING-AOU-002.md) — OpenAlex 파이프 배치 조회 및 SSRF/크기 상한/중앙 Rate Limit·예산 가드 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-003`](CL-ING-AOU-003.md) — arXiv Atom XML 조회 어댑터(SSRF 안전 클라이언트·5MB 상한·중앙 Rate Limiter 3.1초·Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-008`](CL-ING-AOU-008.md) — Redis Lua 원자적 토큰 버킷 Rate Limiter(장애 시 인메모리 절반 속도 폴백) (`ingestion/adapter-out`)
- [`CL-ING-AOU-009`](CL-ING-AOU-009.md) — DBLP CS/AI Spoke 보강 어댑터(DOI 조회·DBLP 별칭·워크숍 분리·CircuitBreaker/Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-010`](CL-ING-AOU-010.md) — Europe PMC BIOMED_HEALTH Spoke 플러그인(PMID/PMCID·MeSH·출판유형·OA JATS 보강) (`ingestion/adapter-out`)
- [`CL-ING-AOU-011`](CL-ING-AOU-011.md) — Semantic Scholar Batch API(x-api-key·1 RPS Lua·Bulkhead·CircuitBreaker) 영향력 인용·OA PDF 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-013`](CL-ING-AOU-013.md) — Semantic Scholar /references·/citations 인용 문맥 조회 어댑터(공유 CB/Bulkhead·외부 RateLimit) (`ingestion/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
<!-- AUTO-INDEX:END -->
