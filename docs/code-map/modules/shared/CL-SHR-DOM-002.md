---
id: CL-SHR-DOM-002
feature: shared
layer: domain
file: backend/src/main/java/com/citelens/shared/domain/ErrorCode.java
reqs: [SHARED]
pattern: ErrorCatalog
---

# CL-SHR-DOM-002 — `ErrorCode`

## 1. 책임과 비책임 경계
- **책임:** 도메인/애플리케이션 전반의 표준 오류 코드·기본 제목·HTTP 상태 정수 매핑을 단일 열거형으로 관리한다.
- **비책임:** Spring `ProblemDetail` 직렬화(`CL-SHR-AIN-001` 담당).

## 2. 공개 계약 및 불변식
- `httpStatus()`(순수 `int`), `code()`, `defaultTitle()` 제공.
- `EXTERNAL_LLM_ERROR(502, ...)`, `EXTERNAL_SOURCE_ERROR(502, ...)` 포함(`v1.0` 추가).

## 3. 적용 OOP 패턴 및 선택 근거
- Spring `HttpStatus`를 import하지 않아 `domain` 계층 순수 Java 21 제약을 100% 유지한다.

## 4. 연관 컴포넌트 상호작용
- `CL-SHR-DOM-003`(`DomainException`) 및 `CL-SHR-AIN-001`(`GlobalProblemExceptionHandler`)이 참조한다.

## 5. 수정 시 에이전트 주의사항
- 새 오류 코드 추가 시 `docs/api/openapi.yaml`의 `ProblemDetail.errorCode` 계약과 일관되게 관리한다.

## 6. 변경 이력
- `2026-12-23`: `v1.0` 스캐폴딩 최초 작성
- `2026-12-23`: `v1.0` 핵심 기능 — `EXTERNAL_LLM_ERROR`, `EXTERNAL_SOURCE_ERROR` 코드 추가

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-SHR-DOM-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/shared/domain/ErrorCode.java`](../../../../backend/src/main/java/com/citelens/shared/domain/ErrorCode.java) (`46줄`, `java`)
- **Bounded Context / Layer:** `shared` / `domain`
- **요구사항:** `SHARED`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-001`](../filterassist/CL-FLT-AOU-001.md) — Gemini generateContent(flash-lite, thinkingLevel=minimal, CircuitBreaker) 프리셋 어댑터 (`filterassist/adapter-out`)
- [`CL-FLT-APP-001`](../filterassist/CL-FLT-APP-001.md) — 질문 캐시·LLM 폴백·스탬피드 방지 Dry-Run·3단계 자동 완화 오케스트레이션 핸들러 (`filterassist/application`)
- [`CL-ING-AIN-002`](../ingestion/CL-ING-AIN-002.md) — seed-60-papers.json 또는 사용자 지정 arXiv ID 수동 적재 트리거 REST 컨트롤러 (`ingestion/adapter-in`)
- [`CL-ING-AOU-002`](../ingestion/CL-ING-AOU-002.md) — OpenAlex 파이프 배치 조회 및 중앙 Rate Limit·예산 가드 기반 정규화 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-AOU-008`](../ingestion/CL-ING-AOU-008.md) — Redis Lua 원자적 토큰 버킷 Rate Limiter(장애 시 인메모리 절반 속도 폴백) (`ingestion/adapter-out`)
- [`CL-ING-AOU-012`](../ingestion/CL-ING-AOU-012.md) — Redis Lua 원자적 일일 예산 가드(citelens:budget:{source}:{yyyyMMdd}, 장애 시 로컬 DailyBudgetTracker 폴백) (`ingestion/adapter-out`)
- [`CL-ING-DOM-002`](../ingestion/CL-ING-DOM-002.md) — OpenAlex 일일 크레딧 예산(마이크로달러) 원자적 추적 및 하드캡 차단기 (`ingestion/domain`)
- [`CL-JOB-APP-001`](../analysisjob/CL-JOB-APP-001.md) — 동료심사 검증·Short-Lock·DB Unique·Transactional Outbox 원자 등록 핸들러 (`analysisjob/application`)
- [`CL-JOB-APP-002`](../analysisjob/CL-JOB-APP-002.md) — 비동기 분석 작업 상태 단건 조회 핸들러 (`analysisjob/application`)
- [`CL-LNS-AIN-003`](../lens/CL-LNS-AIN-003.md) — 저자 관점 5축 조회·본문 비동기 Outbox 등록(202)·초록 동기 분석(200) 컨트롤러 (`lens/adapter-in`)
- [`CL-LNS-AOU-002`](../lens/CL-LNS-AOU-002.md) — Gemini generateContent(x-goog-api-key, responseJsonSchema, 단일 축 재시도) 어댑터 (`lens/adapter-out`)
- [`CL-LNS-APP-002`](../lens/CL-LNS-APP-002.md) — 멱등 확인·외부 LLM 호출·원문 검증(트랜잭션 분리) 기반 초록 관점 추출 핸들러 (`lens/application`)
- [`CL-LNS-APP-003`](../lens/CL-LNS-APP-003.md) — OA 정책 판정·본문 파싱(JATS/GROBID)·원문 검증(>=0.90)·단일 축 1회 재시도 핸들러 (`lens/application`)
- [`CL-PPR-AIN-003`](../paper/CL-PPR-AIN-003.md) — 미생성 논문 pgvector 임베딩 배치 백필 수동 트리거 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-AIN-004`](../paper/CL-PPR-AIN-004.md) — 패싯·인용 허브 Materialized View 무중단 리프레시 수동 트리거 REST 컨트롤러 (`paper/adapter-in`)
- [`CL-PPR-APP-002`](../paper/CL-PPR-APP-002.md) — 트랜잭션 외부에서 Gemini Embedding 2로 미생성 논문 벡터를 백필·저장하는 핸들러 (`paper/application`)
- [`CL-PPR-APP-003`](../paper/CL-PPR-APP-003.md) — Materialized View 무중단 동시 리프레시 유스케이스 핸들러(락 경합 시 409) (`paper/application`)
- [`CL-SHR-AIN-001`](CL-SHR-AIN-001.md) — RFC 7807 ProblemDetail 전역 예외 응답 변환기(Spring MVC 4xx 보존) (`shared/adapter-in`)
- [`CL-SHR-DOM-003`](CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`)
- [`CL-TRE-APP-001`](../dependencytree/CL-TRE-APP-001.md) — 캐시 조회·재귀 CTE 추출·2단계 가지치기·DAG 투영 유스케이스 핸들러 (`dependencytree/application`)
- [`CL-TRE-APP-002`](../dependencytree/CL-TRE-APP-002.md) — Redis 30분 캐시 및 타임아웃 가드 기반 연관 논문 추천 핸들러 (`dependencytree/application`)
- [`CL-TRE-APP-003`](../dependencytree/CL-TRE-APP-003.md) — 철회·우려 논문 하위 1~3홉 폭발 반경 분석 핸들러 (`dependencytree/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/RateLimiterAndDblpIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java)
- [`backend/src/test/java/com/citelens/ingestion/domain/DailyBudgetTrackerUnitTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/domain/DailyBudgetTrackerUnitTest.java)
- [`backend/src/test/java/com/citelens/shared/adapter/in/web/SystemMetaAndErrorIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/shared/adapter/in/web/SystemMetaAndErrorIntegrationTest.java)
- [`backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java`](../../../../backend/src/test/java/com/citelens/shared/domain/PaperIdUnitTest.java)
<!-- AUTO-INDEX:END -->
