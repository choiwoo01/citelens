---
id: CL-PPR-DOM-012
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/DomainProfile.java
reqs: [FR-101, FR-102]
pattern: ValueEnum
---

# CL-PPR-DOM-012 — `DomainProfile`

## 1. 책임과 비책임 경계
- **책임:** 연구 분야 프로파일(`CS_AI`, `BIOMED_HEALTH`, `GENERAL`) 정의 및 OpenAlex `domain`/`field` 매핑을 담당한다.
- **비책임:** 분야별 외부 API 호출(`ingestion` 어댑터 담당).

## 2. 공개 계약 및 불변식
- `fromOpenAlexDomainField(String domain, String field)` -> `CS_AI | BIOMED_HEALTH | GENERAL`.

## 3. 적용 OOP 패턴 및 선택 근거
- 순수 Java 21 `enum`으로 `PaperEnrichmentPort.supports()` 전략 분기와 검색 필터의 타입 안전성을 보장한다.

## 4. 연관 컴포넌트 상호작용
- `CL-PPR-DOM-009`, `CL-PPR-DOM-010`, `CL-PPR-DOM-016`, `CL-ING-POU-003` 등이 참조한다.

## 5. 수정 시 에이전트 주의사항
- 신규 분야 추가 시 `V5+` CHECK 제약과 `openapi.yaml` `DomainProfile` Enum을 함께 동기화한다.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-012`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/DomainProfile.java`](../../../../backend/src/main/java/com/citelens/paper/domain/DomainProfile.java) (`34줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-101`, `FR-102`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AIN-002`](../filterassist/CL-FLT-AIN-002.md) — 자연어 필터 프리셋 추천 및 Dry-Run 미리보기 REST 컨트롤러 (`filterassist/adapter-in`)
- [`CL-FLT-AOU-001`](../filterassist/CL-FLT-AOU-001.md) — Gemini generateContent(flash-lite, thinkingLevel=minimal, CircuitBreaker) 프리셋 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — statement_timeout·LIMIT 1001 상한 집계·부분 인덱스·제외 논문 건수 Dry-Run 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-AOU-004`](../filterassist/CL-FLT-AOU-004.md) — Dry-Run 샘플 논문 ResultSet을 PaperSummaryView로 명시적 매핑하는 행 매퍼 (`filterassist/adapter-out`)
- [`CL-FLT-APP-001`](../filterassist/CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)
- [`CL-FLT-DOM-006`](../filterassist/CL-FLT-DOM-006.md) — 순서 불변 정규화 질문·필터 AST SHA-256 캐시 해시 생성기 (`filterassist/domain`)
- [`CL-FLT-PIN-001`](../filterassist/CL-FLT-PIN-001.md) — 자연어 필터 프리셋 추천·Dry-Run·자동 완화 유스케이스 인바운드 포트 (`filterassist/port-in`)
- [`CL-FLT-POU-001`](../filterassist/CL-FLT-POU-001.md) — 외부 LLM(Gemini) 3종 필터 프리셋 AST 생성 포트 (`filterassist/port-out`)
- [`CL-FLT-POU-002`](../filterassist/CL-FLT-POU-002.md) — PostgreSQL statement_timeout 가드 기반 고속 Dry-Run 집계 포트 (`filterassist/port-out`)
- [`CL-ING-AOU-004`](../ingestion/CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`)
- [`CL-ING-AOU-006`](../ingestion/CL-ING-AOU-006.md) — Retraction Watch CSV 로컬 사전 기반 철회·우려 표명 구분 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-007`](../ingestion/CL-ING-AOU-007.md) — DOAJ OA 동료심사 저널 로컬 화이트리스트 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-009`](../ingestion/CL-ING-AOU-009.md) — DBLP CS/AI Spoke 보강 어댑터(DOI 조회·DBLP 별칭·워크숍 분리·CircuitBreaker/Bulkhead) (`ingestion/adapter-out`)
- [`CL-ING-AOU-010`](../ingestion/CL-ING-AOU-010.md) — Europe PMC BIOMED_HEALTH Spoke 플러그인(PMID/PMCID·MeSH·출판유형·OA JATS 보강) (`ingestion/adapter-out`)
- [`CL-ING-AOU-011`](../ingestion/CL-ING-AOU-011.md) — Semantic Scholar Batch API(x-api-key·1 RPS Lua·Bulkhead·CircuitBreaker) 영향력 인용·OA PDF 보강 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-018`](../ingestion/CL-ING-AOU-018.md) — XXE 방어·크기 상한·오류 엔트리 거부·ID 일치 검증이 적용된 arXiv Atom XML 파서 (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 실시간 Paper Import 외부 식별자 대소문자 무관 조회·병합 리다이렉트 해석 및 요약 매핑 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-DOM-006`](../ingestion/CL-ING-DOM-006.md) — 실시간 Paper Import 결과 요약 불변 도메인 모델 (`ingestion/domain`)
- [`CL-ING-POU-003`](../ingestion/CL-ING-POU-003.md) — Hub-and-Spoke 분야별·신뢰성 보강(Enrichment) 어댑터 전략 포트 (`ingestion/port-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — paper_lenses JSONB(검증·누락 축 복원), 본문 후보 조회 및 완료 작업 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-DOM-009`](../lens/CL-LNS-DOM-009.md) — 본문 근거 검증 분석 대상 논문 메타 스냅샷(OA 라이선스·PMCID·분야 포함) (`lens/domain`)
- [`CL-PPR-AIN-002`](CL-PPR-AIN-002.md) — 고급 필터·분야 프로파일·동료심사·Keyset 페이징 논문 검색 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 어휘·벡터 검색 어댑터 공용 SQL SELECT/WHERE 조건 빌더 및 ResultSet 매퍼 (`paper/adapter-out`)
- [`CL-PPR-DOM-009`](CL-PPR-DOM-009.md) — 논문 고급 필터·분야 프로파일·동료심사 신뢰 조건 불변 record (`paper/domain`)
- [`CL-PPR-DOM-010`](CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`)
- [`CL-PPR-DOM-016`](CL-PPR-DOM-016.md) — 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record (`paper/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/FilterAssistAndExp02IntegrationTest.java)
- [`backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/filterassist/domain/FilterAssistDomainUnitTest.java)
- [`backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
