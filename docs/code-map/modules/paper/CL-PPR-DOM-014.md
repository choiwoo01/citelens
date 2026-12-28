---
id: CL-PPR-DOM-014
feature: paper
layer: domain
file: backend/src/main/java/com/citelens/paper/domain/ReviewStatus.java
reqs: [FR-101, FR-102, FR-302, FR-401, NFR-04]
pattern: ValueEnum
---

# CL-PPR-DOM-014 — `ReviewStatus`

## 1. 책임과 비책임 경계
- **책임:** 동료심사·사후 철회 상태(`VERIFIED_HIGH`, `PEER_REVIEWED`, `CONCERN_FLAGGED`, `PREPRINT`, `RETRACTED`, `EXCLUDED_NOISE`) 및 검색/Lens 허용 여부 헬퍼를 제공한다.
- **비책임:** 다중 신호 판정 알고리즘(`CL-PPR-DOM-017` 담당).

## 2. 공개 계약 및 불변식
- `isPeerReviewedStrict()`, `isVisibleWithPeerReview()`, `isAllowedForLensExtraction()`.

## 3. 적용 OOP 패턴 및 선택 근거
- 도메인 상태별 허용 정책을 Enum 메서드로 캡슐화해 컨트롤러/핸들러의 중복 조건문을 제거한다.

## 4. 연관 컴포넌트 상호작용
- `CL-PPR-DOM-017`, `CL-LNS-DOM-005`, `CL-LNS-APP-002`, `CL-PPR-AOU-001`이 참조한다.

## 5. 수정 시 에이전트 주의사항
- `RETRACTED`/`PREPRINT`/`EXCLUDED_NOISE`는 기본 `isAllowedForLensExtraction() == false` 불변식을 유지한다.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-DOM-014`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/domain/ReviewStatus.java`](../../../../backend/src/main/java/com/citelens/paper/domain/ReviewStatus.java) (`32줄`, `java`)
- **Bounded Context / Layer:** `paper` / `domain`
- **요구사항:** `FR-101`, `FR-102`, `FR-302`, `FR-401`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-004`](../filterassist/CL-FLT-AOU-004.md) — Dry-Run 샘플 논문 ResultSet을 PaperSummaryView로 명시적 매핑하는 행 매퍼 (`filterassist/adapter-out`)
- [`CL-ING-AOU-004`](../ingestion/CL-ING-AOU-004.md) — OpenAlex Work JSON 전체 locations 순회·FWCI·Topics·동료심사 신호 매퍼 (`ingestion/adapter-out`)
- [`CL-ING-AOU-018`](../ingestion/CL-ING-AOU-018.md) — XXE 방어·크기 상한·오류 엔트리 거부·ID 일치 검증이 적용된 arXiv Atom XML 파서 (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 실시간 Paper Import 외부 식별자 대소문자 무관 조회·병합 리다이렉트 해석 및 요약 매핑 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-APP-003`](../ingestion/CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)
- [`CL-ING-DOM-006`](../ingestion/CL-ING-DOM-006.md) — 실시간 Paper Import 결과 요약 불변 도메인 모델 (`ingestion/domain`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — analysis_jobs·outbox_events 원자 등록·SKIP LOCKED·Lease 회수·Fencing 어댑터 (`analysisjob/adapter-out`)
- [`CL-JOB-APP-001`](../analysisjob/CL-JOB-APP-001.md) — 동료심사 검증·Short-Lock·DB Unique·Transactional Outbox 원자 등록 핸들러 (`analysisjob/application`)
- [`CL-JOB-POU-001`](../analysisjob/CL-JOB-POU-001.md) — analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트 (`analysisjob/port-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — paper_lenses JSONB(검증·누락 축 복원), 본문 후보 조회 및 완료 작업 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — Diff Lens 단일 배치 조회 및 lens_comparisons JSONB 캐시 영속 어댑터 (`lens/adapter-out`)
- [`CL-LNS-APP-004`](../lens/CL-LNS-APP-004.md) — 0-LLM 5축 비교 매트릭스·422 사전 검증·Single-Flight 종합 캐시·Outbox 큐잉 핸들러 (`lens/application`)
- [`CL-LNS-DOM-005`](../lens/CL-LNS-DOM-005.md) — 초록 기반 관점 추출용 논문 입력 스냅샷 record (동료심사 상태 포함) (`lens/domain`)
- [`CL-LNS-DOM-009`](../lens/CL-LNS-DOM-009.md) — 본문 근거 검증 분석 대상 논문 메타 스냅샷(OA 라이선스·PMCID·분야 포함) (`lens/domain`)
- [`CL-LNS-DOM-010`](../lens/CL-LNS-DOM-010.md) — 다중 논문 5축 비교 매트릭스(Diff Lens) 불변 모델, 버전 포함 SHA-256 해시 및 ID/바이트 정제기 (`lens/domain`)
- [`CL-LNS-POU-005`](../lens/CL-LNS-POU-005.md) — Diff Lens 배치 메타/관점 조회 및 SHA-256 종합 캐시 영속 포트 (`lens/port-out`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 어휘·벡터 검색 어댑터 공용 SQL SELECT/WHERE 조건 빌더 및 ResultSet 매퍼 (`paper/adapter-out`)
- [`CL-PPR-DOM-010`](CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`)
- [`CL-PPR-DOM-016`](CL-PPR-DOM-016.md) — 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record (`paper/domain`)
- [`CL-PPR-DOM-017`](CL-PPR-DOM-017.md) — 다중 신호(locations 전수·RetractionWatch·DOAJ·CWTS·DBLP) 기반 동료심사 및 문서유형 판정기 (`paper/domain`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — PostgreSQL 16 WITH RECURSIVE ... CYCLE + LATERAL + 정밀 절삭 감지 조회 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — statement_timeout(400ms) 가드 기반 Co-citation·Bibliographic Coupling 연관 논문 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — statement_timeout(1s)·truncated 가드 기반 FORWARD 1~3홉 철회 영향 반경(<=100편) 집계 어댑터 (`dependencytree/adapter-out`)
- [`CL-TRE-DOM-003`](../dependencytree/CL-TRE-DOM-003.md) — DB 재귀 CTE 후보 노드 메타데이터(동료심사 상태·FWCI 포함) 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-004`](../dependencytree/CL-TRE-DOM-004.md) — 선행 의존성 트리 DAG 결과(조상 철회·우려·프리프린트 집계 포함) 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-005`](../dependencytree/CL-TRE-DOM-005.md) — 시드 맥락 재가중치·전순서 사이클 제거·연결성 보장 가지치기·오염 집계기 (`dependencytree/domain`)
- [`CL-TRE-DOM-011`](../dependencytree/CL-TRE-DOM-011.md) — Co-citation(Prior) 및 Bibliographic Coupling(Derivative) 연관 논문 추천 결과 불변 record (`dependencytree/domain`)
- [`CL-TRE-DOM-012`](../dependencytree/CL-TRE-DOM-012.md) — 철회·우려 논문의 하위 1~3홉 인용 영향 반경(Blast Radius) 분석 리포트 불변 record (`dependencytree/domain`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/DependencyTreePrunerUnitTest.java)
- [`backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java`](../../../../backend/src/test/java/com/citelens/dependencytree/domain/MainPathAnalyzerUnitTest.java)
- [`backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/EuropePmcEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SemanticScholarEnrichmentIntegrationTest.java)
- [`backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/EvidenceVerifierUnitTest.java)
- [`backend/src/test/java/com/citelens/lens/domain/PaperLensUnitTest.java`](../../../../backend/src/test/java/com/citelens/lens/domain/PaperLensUnitTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/HybridSearchDomainUnitTest.java)
- [`backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java`](../../../../backend/src/test/java/com/citelens/paper/domain/PaperDomainUnitTest.java)
<!-- AUTO-INDEX:END -->
