---
id: CL-ING-POU-003
feature: ingestion
layer: port-out
file: backend/src/main/java/com/citelens/ingestion/application/port/out/PaperEnrichmentPort.java
reqs: [FR-102, FR-501]
pattern: StrategyPort
---

# CL-ING-POU-003 — `PaperEnrichmentPort`

## 1. 책임과 비책임 경계
- **책임:** Hub-and-Spoke 분야별/신뢰성 보강 어댑터가 구현해야 하는 표준 전략 인터페이스를 정의한다.
- **비책임:** 개별 소스(CSV/DBLP/Europe PMC) 구현 세부사항.

## 2. 공개 계약 및 불변식
- `adapterName()`, `supports(DomainProfile profile)`, `enrichBatch(List<NormalizedPaperDraft> drafts)`.

## 3. 적용 OOP 패턴 및 선택 근거
- Strategy 패턴으로 신규 학문 분야(`v1.2` `Europe PMC` 등) 추가 시 코어 수집 핸들러 수정 없이 빈 추가만으로 확장한다(`ADR-007`).

## 4. 연관 컴포넌트 상호작용
- `CL-ING-APP-001`이 `List<PaperEnrichmentPort>`를 주입받아 순차 실행하고, `CL-ING-AOU-006`/`CL-ING-AOU-007`이 구현한다.

## 5. 수정 시 에이전트 주의사항
- 구현체는 반드시 멱등적이어야 하며 외부 API 장애 시 전체 배치를 중단시키지 않는 폴백을 권장한다.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성 (`ADR-007`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-POU-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/port/out/PaperEnrichmentPort.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/port/out/PaperEnrichmentPort.java) (`23줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `port-out`
- **요구사항:** `FR-102`, `FR-501`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-006`](CL-ING-AOU-006.md) — Retraction Watch CSV 로컬 사전 기반 철회·우려 표명 구분 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-007`](CL-ING-AOU-007.md) — DOAJ OA 동료심사 저널 로컬 화이트리스트 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-009`](CL-ING-AOU-009.md) — DBLP CS/AI Spoke 보강 어댑터(DOI 조회·DBLP 별칭·워크숍 분리·CircuitBreaker/Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-010`](CL-ING-AOU-010.md) — Europe PMC BIOMED_HEALTH Spoke 플러그인(PMID/PMCID·MeSH·출판유형·OA JATS 보강) (`ingestion/adapter-out`)
- [`CL-ING-AOU-011`](CL-ING-AOU-011.md) — Semantic Scholar Batch API(x-api-key·1 RPS Lua·Bulkhead·CircuitBreaker) 영향력 인용·OA PDF 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-APP-001`](CL-ING-APP-001.md) — Snowball 역방향 확장(Batch Coalescing) 및 Hub-and-Spoke 보강 적재 핸들러 (`ingestion/application`)
- [`CL-ING-APP-003`](CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
