# CiteLens 코드 맵 인덱스 (`INDEX.md`)

> 자동 생성 파일입니다. 직접 수정하지 말고 `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync`를 실행하세요.

## 1. 현황 요약

| 지표 | 값 |
| --- | --- |
| 등록 컴포넌트 수 | `72` |
| 활성 Feature (Bounded Context) 수 | `6` |
| 정방향/크로스스택 의존 엣지 수 | `159` |
| 공유 DB 테이블 / REST 엔드포인트 | `6` / `4` |
| 감지된 테스트 파일 수 | `14` |

## 2. Feature / Layer별 컴포넌트 카탈로그

### Feature: `analysisjob` (1)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-JOB-SQL-001` | `migration` | `SQL Migration` | analysis_jobs Short-Lock/Lease 상태 및 outbox_events 비동기 발행 테이블 생성 | [`V4__init_analysis_jobs_and_outbox.sql`](../../backend/src/main/resources/db/migration/V4__init_analysis_jobs_and_outbox.sql) | [문서](modules/analysisjob/CL-JOB-SQL-001.md) | `0` |

### Feature: `dependencytree` (2)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-TRE-MDL-001` | `model` | `Model` | 선행 의존성 트리 DAG 노드·간선·메타 타입 정의 | [`treeTypes.ts`](../../frontend/src/features/dependencytree/model/treeTypes.ts) | [문서](modules/dependencytree/CL-TRE-MDL-001.md) | `0` |
| `CL-TRE-SQL-001` | `migration` | `SQL Migration` | citation_edges 테이블 및 양방향 커버링·LATERAL Top-M 인덱스 생성 | [`V2__init_citation_edges.sql`](../../backend/src/main/resources/db/migration/V2__init_citation_edges.sql) | [문서](modules/dependencytree/CL-TRE-SQL-001.md) | `0` |

### Feature: `ingestion` (10)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-ING-AOU-001` | `adapter-out` | `JdbcBatchAdapter` | JDBC Batch 및 ON CONFLICT 기반 논문·별칭·인용 간선 멱등 대량 Upsert 어댑터 | [`JdbcBulkPaperUpsertAdapter.java`](../../backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/JdbcBulkPaperUpsertAdapter.java) | [문서](modules/ingestion/CL-ING-AOU-001.md) | `0` |
| `CL-ING-AOU-002` | `adapter-out` | `AntiCorruptionAdapter` | OpenAlex 파이프 배치 조회 및 예산 가드 기반 정규화 변환 어댑터 | [`OpenAlexBatchAdapter.java`](../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/OpenAlexBatchAdapter.java) | [문서](modules/ingestion/CL-ING-AOU-002.md) | `0` |
| `CL-ING-AOU-003` | `adapter-out` | `RateLimitedAdapter` | arXiv Atom XML 단건·소량 조회 어댑터(3.1초 간격 및 단일 동시성 준수) | [`ArxivMetadataAdapter.java`](../../backend/src/main/java/com/citelens/ingestion/adapter/out/external/ArxivMetadataAdapter.java) | [문서](modules/ingestion/CL-ING-AOU-003.md) | `0` |
| `CL-ING-APP-001` | `application` | `UseCaseHandler` | Snowball 역방향 확장(Batch Coalescing) 시드 적재 유스케이스 핸들러 | [`IngestSeedCorpusHandler.java`](../../backend/src/main/java/com/citelens/ingestion/application/service/IngestSeedCorpusHandler.java) | [문서](modules/ingestion/CL-ING-APP-001.md) | `0` |
| `CL-ING-CFG-001` | `config` | `BeanConfig` | 학술 API RestClient 타임아웃 설정 및 일일 예산 추적기 빈 등록 | [`IngestionConfig.java`](../../backend/src/main/java/com/citelens/ingestion/config/IngestionConfig.java) | [문서](modules/ingestion/CL-ING-CFG-001.md) | `0` |
| `CL-ING-DOM-001` | `domain` | `ValueObject` | 시드 적재 배치 실행 결과 요약 불변 record | [`IngestionSummary.java`](../../backend/src/main/java/com/citelens/ingestion/domain/IngestionSummary.java) | [문서](modules/ingestion/CL-ING-DOM-001.md) | `2` |
| `CL-ING-DOM-002` | `domain` | `DomainGuard` | OpenAlex 일일 크레딧 예산(마이크로달러) 원자적 추적 및 하드캡 차단기 | [`DailyBudgetTracker.java`](../../backend/src/main/java/com/citelens/ingestion/domain/DailyBudgetTracker.java) | [문서](modules/ingestion/CL-ING-DOM-002.md) | `2` |
| `CL-ING-PIN-001` | `port-in` | `InboundPort` | Snowball 시드 코퍼스 역방향 적재 유스케이스 포트 | [`IngestSeedCorpusUseCase.java`](../../backend/src/main/java/com/citelens/ingestion/application/port/in/IngestSeedCorpusUseCase.java) | [문서](modules/ingestion/CL-ING-PIN-001.md) | `1` |
| `CL-ING-POU-001` | `port-out` | `OutboundPort` | 외부 학술 API 배치 조회 반부패 계층(ACL) 포트 | [`AcademicBatchSourcePort.java`](../../backend/src/main/java/com/citelens/ingestion/application/port/out/AcademicBatchSourcePort.java) | [문서](modules/ingestion/CL-ING-POU-001.md) | `2` |
| `CL-ING-POU-002` | `port-out` | `OutboundPort` | JDBC Batch 멱등 Upsert 영속화 포트 | [`BulkPaperUpsertPort.java`](../../backend/src/main/java/com/citelens/ingestion/application/port/out/BulkPaperUpsertPort.java) | [문서](modules/ingestion/CL-ING-POU-002.md) | `2` |

### Feature: `lens` (22)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-LNS-AIN-001` | `adapter-in` | `ResponseDtoRecord` | PaperLensResponse OpenAPI 1:1 매핑 응답 DTO | [`PaperLensResponseDto.java`](../../backend/src/main/java/com/citelens/lens/adapter/in/web/PaperLensResponseDto.java) | [문서](modules/lens/CL-LNS-AIN-001.md) | `1` |
| `CL-LNS-AIN-002` | `adapter-in` | `ResponseDtoRecord` | AnalysisJobResponse OpenAPI 1:1 매핑 응답 DTO | [`AnalysisJobResponseDto.java`](../../backend/src/main/java/com/citelens/lens/adapter/in/web/AnalysisJobResponseDto.java) | [문서](modules/lens/CL-LNS-AIN-002.md) | `1` |
| `CL-LNS-AIN-003` | `adapter-in` | `RestController` | 저자 관점 5축 조회 및 초록 기반 분석 실행(v1.0 Baseline) REST 컨트롤러 | [`PaperLensController.java`](../../backend/src/main/java/com/citelens/lens/adapter/in/web/PaperLensController.java) | [문서](modules/lens/CL-LNS-AIN-003.md) | `0` |
| `CL-LNS-AOU-001` | `adapter-out` | `JdbcRepositoryAdapter` | paper_lenses JSONB 및 analysis_jobs 완료 레코드 영속·조회 어댑터 | [`JdbcPaperLensAdapter.java`](../../backend/src/main/java/com/citelens/lens/adapter/out/persistence/JdbcPaperLensAdapter.java) | [문서](modules/lens/CL-LNS-AOU-001.md) | `0` |
| `CL-LNS-AOU-002` | `adapter-out` | `ExternalLlmAdapter` | Gemini generateContent(x-goog-api-key, responseJsonSchema, thinkingLevel) 어댑터 | [`GeminiLensAdapter.java`](../../backend/src/main/java/com/citelens/lens/adapter/out/external/GeminiLensAdapter.java) | [문서](modules/lens/CL-LNS-AOU-002.md) | `0` |
| `CL-LNS-API-001` | `api` | `ApiClient` | 5축 저자 관점 조회 및 초록 기반 분석 실행 REST 클라이언트 | [`lensApi.ts`](../../frontend/src/features/lens/api/lensApi.ts) | [문서](modules/lens/CL-LNS-API-001.md) | `1` |
| `CL-LNS-APP-001` | `application` | `UseCaseHandler` | 저장된 저자 관점 조회 유스케이스 핸들러 | [`GetPaperLensHandler.java`](../../backend/src/main/java/com/citelens/lens/application/service/GetPaperLensHandler.java) | [문서](modules/lens/CL-LNS-APP-001.md) | `0` |
| `CL-LNS-APP-002` | `application` | `UseCaseHandler` | 멱등 확인 및 외부 LLM 호출(트랜잭션 분리) 기반 초록 관점 추출 핸들러 | [`ExtractAbstractLensHandler.java`](../../backend/src/main/java/com/citelens/lens/application/service/ExtractAbstractLensHandler.java) | [문서](modules/lens/CL-LNS-APP-002.md) | `0` |
| `CL-LNS-CMP-001` | `components` | `PresentationalComponent` | 5축 저자 관점 카드 및 신뢰도 배지 표시 컴포넌트 | [`PaperLensPanel.tsx`](../../frontend/src/features/lens/components/PaperLensPanel.tsx) | [문서](modules/lens/CL-LNS-CMP-001.md) | `1` |
| `CL-LNS-DOM-001` | `domain` | `ValueEnum` | 단일 논문 저자 관점 5축 코드 열거형 | [`LensAxisType.java`](../../backend/src/main/java/com/citelens/lens/domain/LensAxisType.java) | [문서](modules/lens/CL-LNS-DOM-001.md) | `4` |
| `CL-LNS-DOM-002` | `domain` | `SealedResultType` | 관점 축 검증 결과(Verified | OmittedUnverified) sealed interface | [`VerificationStatus.java`](../../backend/src/main/java/com/citelens/lens/domain/VerificationStatus.java) | [문서](modules/lens/CL-LNS-DOM-002.md) | `0` |
| `CL-LNS-DOM-003` | `domain` | `ValueObject` | 프롬프트 버전 식별자 불변 값 객체 | [`PromptVersion.java`](../../backend/src/main/java/com/citelens/lens/domain/PromptVersion.java) | [문서](modules/lens/CL-LNS-DOM-003.md) | `3` |
| `CL-LNS-DOM-004` | `domain` | `DomainAggregate` | 5축 저자 관점 분석 결과 불변 도메인 모델 | [`PaperLens.java`](../../backend/src/main/java/com/citelens/lens/domain/PaperLens.java) | [문서](modules/lens/CL-LNS-DOM-004.md) | `9` |
| `CL-LNS-DOM-005` | `domain` | `ValueObject` | 초록 기반 관점 추출용 논문 입력 스냅샷 record | [`PaperAbstractSnapshot.java`](../../backend/src/main/java/com/citelens/lens/domain/PaperAbstractSnapshot.java) | [문서](modules/lens/CL-LNS-DOM-005.md) | `5` |
| `CL-LNS-HOK-001` | `hooks` | `DataHook` | 저자 관점 5축 조회·분석 실행 상태 관리 React 훅 | [`usePaperLens.ts`](../../frontend/src/features/lens/hooks/usePaperLens.ts) | [문서](modules/lens/CL-LNS-HOK-001.md) | `1` |
| `CL-LNS-MDL-001` | `model` | `Model` | 저자 관점 5축 및 원문 문장 근거 검증 응답 타입 정의 | [`lensTypes.ts`](../../frontend/src/features/lens/model/lensTypes.ts) | [문서](modules/lens/CL-LNS-MDL-001.md) | `3` |
| `CL-LNS-PIN-001` | `port-in` | `InboundPort` | 저장된 저자 관점 5축 결과 조회 유스케이스 포트 | [`GetPaperLensUseCase.java`](../../backend/src/main/java/com/citelens/lens/application/port/in/GetPaperLensUseCase.java) | [문서](modules/lens/CL-LNS-PIN-001.md) | `2` |
| `CL-LNS-PIN-002` | `port-in` | `InboundPort` | 초록 기반 5축 저자 관점 추출 작업 실행(v1.0 동기 Baseline) 유스케이스 포트 | [`ExtractAbstractLensUseCase.java`](../../backend/src/main/java/com/citelens/lens/application/port/in/ExtractAbstractLensUseCase.java) | [문서](modules/lens/CL-LNS-PIN-002.md) | `5` |
| `CL-LNS-POU-001` | `port-out` | `OutboundPort` | 저자 관점 및 완료 작업 레코드 영속화 포트 | [`PaperLensRepositoryPort.java`](../../backend/src/main/java/com/citelens/lens/application/port/out/PaperLensRepositoryPort.java) | [문서](modules/lens/CL-LNS-POU-001.md) | `3` |
| `CL-LNS-POU-002` | `port-out` | `OutboundPort` | 관점 추출용 논문 초록 스냅샷 조회 포트 | [`LensPaperSourcePort.java`](../../backend/src/main/java/com/citelens/lens/application/port/out/LensPaperSourcePort.java) | [문서](modules/lens/CL-LNS-POU-002.md) | `2` |
| `CL-LNS-POU-003` | `port-out` | `OutboundPort` | 외부 LLM(Gemini) 5축 저자 관점 추출 포트 | [`LensLlmPort.java`](../../backend/src/main/java/com/citelens/lens/application/port/out/LensLlmPort.java) | [문서](modules/lens/CL-LNS-POU-003.md) | `2` |
| `CL-LNS-SQL-001` | `migration` | `SQL Migration` | paper_lenses 5축 저자 관점 JSONB 및 prompt_version 버전 관리 스키마 생성 | [`V3__init_paper_lenses.sql`](../../backend/src/main/resources/db/migration/V3__init_paper_lenses.sql) | [문서](modules/lens/CL-LNS-SQL-001.md) | `0` |

### Feature: `paper` (23)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-PPR-AIN-001` | `adapter-in` | `ResponseDtoRecord` | 논문 검색 응답 OpenAPI 1:1 매핑 DTO 및 명시적 Mapper | [`PaperSearchResponseDto.java`](../../backend/src/main/java/com/citelens/paper/adapter/in/web/PaperSearchResponseDto.java) | [문서](modules/paper/CL-PPR-AIN-001.md) | `1` |
| `CL-PPR-AIN-002` | `adapter-in` | `RestController` | 고급 필터·Keyset 페이징 논문 검색 REST 컨트롤러 | [`PaperSearchController.java`](../../backend/src/main/java/com/citelens/paper/adapter/in/web/PaperSearchController.java) | [문서](modules/paper/CL-PPR-AIN-002.md) | `0` |
| `CL-PPR-AOU-001` | `adapter-out` | `JdbcQueryAdapter` | GIN(tsvector/pg_trgm/categories) 및 Keyset 커서 기반 명시적 SQL 검색 어댑터 | [`JdbcPaperSearchAdapter.java`](../../backend/src/main/java/com/citelens/paper/adapter/out/persistence/JdbcPaperSearchAdapter.java) | [문서](modules/paper/CL-PPR-AOU-001.md) | `0` |
| `CL-PPR-API-001` | `api` | `ApiClient` | 고급 필터 및 Keyset 페이징 논문 검색 REST 클라이언트 | [`paperApi.ts`](../../frontend/src/features/paper/api/paperApi.ts) | [문서](modules/paper/CL-PPR-API-001.md) | `1` |
| `CL-PPR-APP-001` | `application` | `UseCaseHandler` | 고급 필터 검색 및 limit+1 Keyset 커서 생성 유스케이스 핸들러 | [`SearchPapersQueryHandler.java`](../../backend/src/main/java/com/citelens/paper/application/service/SearchPapersQueryHandler.java) | [문서](modules/paper/CL-PPR-APP-001.md) | `0` |
| `CL-PPR-CFG-001` | `config` | `BeanConfig` | venue-dictionary.json 로드 및 paper 도메인 정책 빈 조립 | [`PaperDomainConfig.java`](../../backend/src/main/java/com/citelens/paper/config/PaperDomainConfig.java) | [문서](modules/paper/CL-PPR-CFG-001.md) | `0` |
| `CL-PPR-CMP-001` | `components` | `PresentationalComponent` | 고급 필터 검색바·논문 목록·Keyset 더보기 UI 패널 | [`PaperSearchPanel.tsx`](../../frontend/src/features/paper/components/PaperSearchPanel.tsx) | [문서](modules/paper/CL-PPR-CMP-001.md) | `1` |
| `CL-PPR-DOM-001` | `domain` | `ValueObject` | DOI 정규화 및 10.48550/arxiv.* 프리프린트 강등 식별 값 객체 | [`Doi.java`](../../backend/src/main/java/com/citelens/paper/domain/Doi.java) | [문서](modules/paper/CL-PPR-DOM-001.md) | `1` |
| `CL-PPR-DOM-002` | `domain` | `ValueObject` | arXiv ID 정규화 및 버전 접미사(vN) 분리 값 객체 | [`ArxivId.java`](../../backend/src/main/java/com/citelens/paper/domain/ArxivId.java) | [문서](modules/paper/CL-PPR-DOM-002.md) | `2` |
| `CL-PPR-DOM-003` | `domain` | `ValueEnum` | 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2) 열거형 | [`ExternalIdType.java`](../../backend/src/main/java/com/citelens/paper/domain/ExternalIdType.java) | [문서](modules/paper/CL-PPR-DOM-003.md) | `4` |
| `CL-PPR-DOM-004` | `domain` | `ValueEnum` | 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 | [`VenueTier.java`](../../backend/src/main/java/com/citelens/paper/domain/VenueTier.java) | [문서](modules/paper/CL-PPR-DOM-004.md) | `7` |
| `CL-PPR-DOM-005` | `domain` | `DomainPolicy` | 학회·저널 별칭 사전 기반 VenueTier 분류 정책 | [`VenueClassifier.java`](../../backend/src/main/java/com/citelens/paper/domain/VenueClassifier.java) | [문서](modules/paper/CL-PPR-DOM-005.md) | `2` |
| `CL-PPR-DOM-006` | `domain` | `DomainPolicy` | 라플라스 스무딩 기반 최근 피인용 가속도 계산기 | [`CitationAccelerationCalculator.java`](../../backend/src/main/java/com/citelens/paper/domain/CitationAccelerationCalculator.java) | [문서](modules/paper/CL-PPR-DOM-006.md) | `2` |
| `CL-PPR-DOM-007` | `domain` | `ValueEnum` | 논문 검색 정렬 기준 열거형 | [`PaperSortBy.java`](../../backend/src/main/java/com/citelens/paper/domain/PaperSortBy.java) | [문서](modules/paper/CL-PPR-DOM-007.md) | `4` |
| `CL-PPR-DOM-008` | `domain` | `ValueObject` | Base64 URL-safe Keyset 커서 인코딩·디코딩 불변 값 객체 | [`KeysetCursor.java`](../../backend/src/main/java/com/citelens/paper/domain/KeysetCursor.java) | [문서](modules/paper/CL-PPR-DOM-008.md) | `4` |
| `CL-PPR-DOM-009` | `domain` | `ValueObject` | 논문 고급 필터 검색 조건 불변 record 및 범위 불변식 검증 | [`PaperFilterCriteria.java`](../../backend/src/main/java/com/citelens/paper/domain/PaperFilterCriteria.java) | [문서](modules/paper/CL-PPR-DOM-009.md) | `5` |
| `CL-PPR-DOM-010` | `domain` | `ReadModelRecord` | 논문 검색 결과 요약 읽기 모델 불변 record | [`PaperSummaryView.java`](../../backend/src/main/java/com/citelens/paper/domain/PaperSummaryView.java) | [문서](modules/paper/CL-PPR-DOM-010.md) | `5` |
| `CL-PPR-DOM-011` | `domain` | `ValueObject` | 외부 학술 소스에서 정규화된 논문 적재 초안 record | [`NormalizedPaperDraft.java`](../../backend/src/main/java/com/citelens/paper/domain/NormalizedPaperDraft.java) | [문서](modules/paper/CL-PPR-DOM-011.md) | `5` |
| `CL-PPR-HOK-001` | `hooks` | `DataHook` | 고급 필터 검색 및 Keyset 추가 로드 상태 관리 React 훅 | [`usePaperSearch.ts`](../../frontend/src/features/paper/hooks/usePaperSearch.ts) | [문서](modules/paper/CL-PPR-HOK-001.md) | `1` |
| `CL-PPR-MDL-001` | `model` | `Model` | 논문 검색·요약 응답 및 정렬/학회 등급 도메인 타입 정의 | [`paperTypes.ts`](../../frontend/src/features/paper/model/paperTypes.ts) | [문서](modules/paper/CL-PPR-MDL-001.md) | `4` |
| `CL-PPR-PIN-001` | `port-in` | `InboundPort` | 고급 필터 및 Keyset 페이징 논문 검색 유스케이스 포트 | [`SearchPapersUseCase.java`](../../backend/src/main/java/com/citelens/paper/application/port/in/SearchPapersUseCase.java) | [문서](modules/paper/CL-PPR-PIN-001.md) | `2` |
| `CL-PPR-POU-001` | `port-out` | `OutboundPort` | 논문 검색 SQL 조회 아웃바운드 포트(CQRS Read Port) | [`PaperSearchQueryPort.java`](../../backend/src/main/java/com/citelens/paper/application/port/out/PaperSearchQueryPort.java) | [문서](modules/paper/CL-PPR-POU-001.md) | `2` |
| `CL-PPR-SQL-001` | `migration` | `SQL Migration` | pg_trgm 확장 및 papers, paper_external_ids 초기 스키마와 검색·필터 인덱스 생성 | [`V1__init_extensions_and_papers.sql`](../../backend/src/main/resources/db/migration/V1__init_extensions_and_papers.sql) | [문서](modules/paper/CL-PPR-SQL-001.md) | `3` |

### Feature: `shared` (14)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-SHR-AIN-001` | `adapter-in` | `ProblemDetailAdvice` | RFC 7807 ProblemDetail 전역 예외 응답 변환기 | [`GlobalProblemExceptionHandler.java`](../../backend/src/main/java/com/citelens/shared/adapter/in/web/GlobalProblemExceptionHandler.java) | [문서](modules/shared/CL-SHR-AIN-001.md) | `0` |
| `CL-SHR-AIN-002` | `adapter-in` | `RestController` | 런타임 LLM·프롬프트 버전 메타 정보 조회 REST 컨트롤러 | [`SystemMetaController.java`](../../backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaController.java) | [문서](modules/shared/CL-SHR-AIN-002.md) | `0` |
| `CL-SHR-AIN-003` | `adapter-in` | `ResponseDtoRecord` | 시스템 메타 정보 REST 응답 불변 record | [`SystemMetaResponse.java`](../../backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaResponse.java) | [문서](modules/shared/CL-SHR-AIN-003.md) | `1` |
| `CL-SHR-API-001` | `api` | `ApiClient` | RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 | [`httpClient.ts`](../../frontend/src/shared/api/httpClient.ts) | [문서](modules/shared/CL-SHR-API-001.md) | `3` |
| `CL-SHR-CFG-001` | `config` | `BootstrapConfig` | CiteLens Spring Boot 3.3+ 애플리케이션 진입점 | [`CiteLensApplication.java`](../../backend/src/main/java/com/citelens/shared/config/CiteLensApplication.java) | [문서](modules/shared/CL-SHR-CFG-001.md) | `0` |
| `CL-SHR-CFG-002` | `config` | `BeanConfig` | 결정론적 테스트를 위한 UTC Clock 빈 등록 | [`ClockConfig.java`](../../backend/src/main/java/com/citelens/shared/config/ClockConfig.java) | [문서](modules/shared/CL-SHR-CFG-002.md) | `0` |
| `CL-SHR-CFG-003` | `config` | `ConfigPropertiesRecord` | Gemini, 프롬프트 버전, Dry-Run 및 학술 API 외부 설정 불변 record | [`CiteLensRuntimeProperties.java`](../../backend/src/main/java/com/citelens/shared/config/CiteLensRuntimeProperties.java) | [문서](modules/shared/CL-SHR-CFG-003.md) | `6` |
| `CL-SHR-CFG-004` | `config` | `BootstrapEntry` | React 18 애플리케이션 루트 마운트 진입점 | [`main.tsx`](../../frontend/src/main.tsx) | [문서](modules/shared/CL-SHR-CFG-004.md) | `0` |
| `CL-SHR-CMP-001` | `components` | `PresentationalComponent` | CiteLens v1.0 통합 셸(런타임 메타 + 검색 패널 + 5축 관점 패널) | [`App.tsx`](../../frontend/src/App.tsx) | [문서](modules/shared/CL-SHR-CMP-001.md) | `1` |
| `CL-SHR-DOM-001` | `domain` | `ValueObject` | 정규화 논문 식별자(양수 long) 불변 값 객체 | [`PaperId.java`](../../backend/src/main/java/com/citelens/shared/domain/PaperId.java) | [문서](modules/shared/CL-SHR-DOM-001.md) | `12` |
| `CL-SHR-DOM-002` | `domain` | `ErrorCatalog` | 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 | [`ErrorCode.java`](../../backend/src/main/java/com/citelens/shared/domain/ErrorCode.java) | [문서](modules/shared/CL-SHR-DOM-002.md) | `7` |
| `CL-SHR-DOM-003` | `domain` | `DomainException` | ErrorCode를 보유하는 도메인 공통 런타임 예외 | [`DomainException.java`](../../backend/src/main/java/com/citelens/shared/domain/DomainException.java) | [문서](modules/shared/CL-SHR-DOM-003.md) | `6` |
| `CL-SHR-HOK-001` | `hooks` | `DataHook` | 시스템 메타 정보 조회 상태(loading/data/error) 관리 React 훅 | [`useSystemMeta.ts`](../../frontend/src/shared/hooks/useSystemMeta.ts) | [문서](modules/shared/CL-SHR-HOK-001.md) | `1` |
| `CL-SHR-MDL-001` | `model` | `Model` | RFC 7807 ProblemDetail 및 시스템 메타 공용 타입 정의 | [`problemDetail.ts`](../../frontend/src/shared/model/problemDetail.ts) | [문서](modules/shared/CL-SHR-MDL-001.md) | `2` |

## 3. 요구사항(`FR`/`NFR`) 추적 매트릭스

| ID | 요구사항명 | 도입 버전 | 구현 컴포넌트 |
| --- | --- | --- | --- |
| `FR-101` | 연구자 고급 필터 검색 | `v1.0` | [`CL-PPR-AIN-001`](modules/paper/CL-PPR-AIN-001.md), [`CL-PPR-AIN-002`](modules/paper/CL-PPR-AIN-002.md), [`CL-PPR-AOU-001`](modules/paper/CL-PPR-AOU-001.md), [`CL-PPR-API-001`](modules/paper/CL-PPR-API-001.md), [`CL-PPR-APP-001`](modules/paper/CL-PPR-APP-001.md), [`CL-PPR-CFG-001`](modules/paper/CL-PPR-CFG-001.md), [`CL-PPR-CMP-001`](modules/paper/CL-PPR-CMP-001.md), [`CL-PPR-DOM-004`](modules/paper/CL-PPR-DOM-004.md), [`CL-PPR-DOM-005`](modules/paper/CL-PPR-DOM-005.md), [`CL-PPR-DOM-006`](modules/paper/CL-PPR-DOM-006.md), [`CL-PPR-DOM-007`](modules/paper/CL-PPR-DOM-007.md), [`CL-PPR-DOM-008`](modules/paper/CL-PPR-DOM-008.md), [`CL-PPR-DOM-009`](modules/paper/CL-PPR-DOM-009.md), [`CL-PPR-DOM-010`](modules/paper/CL-PPR-DOM-010.md), [`CL-PPR-HOK-001`](modules/paper/CL-PPR-HOK-001.md), [`CL-PPR-MDL-001`](modules/paper/CL-PPR-MDL-001.md), [`CL-PPR-PIN-001`](modules/paper/CL-PPR-PIN-001.md), [`CL-PPR-POU-001`](modules/paper/CL-PPR-POU-001.md), [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md), [`CL-SHR-CMP-001`](modules/shared/CL-SHR-CMP-001.md) |
| `FR-102` | 시드 메타데이터 정규화 적재·병합 | `v1.0` | [`CL-ING-AOU-001`](modules/ingestion/CL-ING-AOU-001.md), [`CL-ING-AOU-002`](modules/ingestion/CL-ING-AOU-002.md), [`CL-ING-AOU-003`](modules/ingestion/CL-ING-AOU-003.md), [`CL-ING-APP-001`](modules/ingestion/CL-ING-APP-001.md), [`CL-ING-DOM-001`](modules/ingestion/CL-ING-DOM-001.md), [`CL-ING-PIN-001`](modules/ingestion/CL-ING-PIN-001.md), [`CL-ING-POU-001`](modules/ingestion/CL-ING-POU-001.md), [`CL-ING-POU-002`](modules/ingestion/CL-ING-POU-002.md), [`CL-PPR-CFG-001`](modules/paper/CL-PPR-CFG-001.md), [`CL-PPR-DOM-001`](modules/paper/CL-PPR-DOM-001.md), [`CL-PPR-DOM-002`](modules/paper/CL-PPR-DOM-002.md), [`CL-PPR-DOM-003`](modules/paper/CL-PPR-DOM-003.md), [`CL-PPR-DOM-004`](modules/paper/CL-PPR-DOM-004.md), [`CL-PPR-DOM-005`](modules/paper/CL-PPR-DOM-005.md), [`CL-PPR-DOM-006`](modules/paper/CL-PPR-DOM-006.md), [`CL-PPR-DOM-011`](modules/paper/CL-PPR-DOM-011.md), [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
| `FR-201` | 자연어 → 구조화 필터 프리셋 변환 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-202` | 고속 Dry-Run 미리보기 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-203` | 과소 결과(0건) 방지 조건 자동 완화 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-301` | 2단계 엣지 가중치 산정·가지치기 | `v1.1` | [`CL-TRE-MDL-001`](modules/dependencytree/CL-TRE-MDL-001.md), [`CL-TRE-SQL-001`](modules/dependencytree/CL-TRE-SQL-001.md) |
| `FR-302` | 사이클 제거·읽기 순서 트리 투영 | `v1.1` | [`CL-TRE-MDL-001`](modules/dependencytree/CL-TRE-MDL-001.md), [`CL-TRE-SQL-001`](modules/dependencytree/CL-TRE-SQL-001.md) |
| `FR-401` | 단일 논문 완결형 5축 저자 관점 추출 | `v1.0/v1.2/v2.0` | [`CL-LNS-AIN-001`](modules/lens/CL-LNS-AIN-001.md), [`CL-LNS-AIN-003`](modules/lens/CL-LNS-AIN-003.md), [`CL-LNS-AOU-001`](modules/lens/CL-LNS-AOU-001.md), [`CL-LNS-AOU-002`](modules/lens/CL-LNS-AOU-002.md), [`CL-LNS-API-001`](modules/lens/CL-LNS-API-001.md), [`CL-LNS-APP-001`](modules/lens/CL-LNS-APP-001.md), [`CL-LNS-APP-002`](modules/lens/CL-LNS-APP-002.md), [`CL-LNS-CMP-001`](modules/lens/CL-LNS-CMP-001.md), [`CL-LNS-DOM-001`](modules/lens/CL-LNS-DOM-001.md), [`CL-LNS-DOM-002`](modules/lens/CL-LNS-DOM-002.md), [`CL-LNS-DOM-003`](modules/lens/CL-LNS-DOM-003.md), [`CL-LNS-DOM-004`](modules/lens/CL-LNS-DOM-004.md), [`CL-LNS-DOM-005`](modules/lens/CL-LNS-DOM-005.md), [`CL-LNS-HOK-001`](modules/lens/CL-LNS-HOK-001.md), [`CL-LNS-MDL-001`](modules/lens/CL-LNS-MDL-001.md), [`CL-LNS-PIN-001`](modules/lens/CL-LNS-PIN-001.md), [`CL-LNS-PIN-002`](modules/lens/CL-LNS-PIN-002.md), [`CL-LNS-POU-001`](modules/lens/CL-LNS-POU-001.md), [`CL-LNS-POU-002`](modules/lens/CL-LNS-POU-002.md), [`CL-LNS-POU-003`](modules/lens/CL-LNS-POU-003.md), [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md), [`CL-SHR-CMP-001`](modules/shared/CL-SHR-CMP-001.md) |
| `FR-402` | 문장 ID 기반 원문 근거 검증·신뢰도 배지 | `v1.2` | [`CL-LNS-AIN-001`](modules/lens/CL-LNS-AIN-001.md), [`CL-LNS-AIN-003`](modules/lens/CL-LNS-AIN-003.md), [`CL-LNS-API-001`](modules/lens/CL-LNS-API-001.md), [`CL-LNS-APP-001`](modules/lens/CL-LNS-APP-001.md), [`CL-LNS-CMP-001`](modules/lens/CL-LNS-CMP-001.md), [`CL-LNS-DOM-002`](modules/lens/CL-LNS-DOM-002.md), [`CL-LNS-DOM-004`](modules/lens/CL-LNS-DOM-004.md), [`CL-LNS-HOK-001`](modules/lens/CL-LNS-HOK-001.md), [`CL-LNS-MDL-001`](modules/lens/CL-LNS-MDL-001.md), [`CL-LNS-PIN-001`](modules/lens/CL-LNS-PIN-001.md), [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md) |
| `FR-501` | 외부 소스 중앙 Rate Limit·배치 병합·예산 통제 | `v1.1` | [`CL-ING-AOU-002`](modules/ingestion/CL-ING-AOU-002.md), [`CL-ING-AOU-003`](modules/ingestion/CL-ING-AOU-003.md), [`CL-ING-APP-001`](modules/ingestion/CL-ING-APP-001.md), [`CL-ING-CFG-001`](modules/ingestion/CL-ING-CFG-001.md), [`CL-ING-DOM-001`](modules/ingestion/CL-ING-DOM-001.md), [`CL-ING-DOM-002`](modules/ingestion/CL-ING-DOM-002.md), [`CL-ING-PIN-001`](modules/ingestion/CL-ING-PIN-001.md), [`CL-ING-POU-001`](modules/ingestion/CL-ING-POU-001.md) |
| `FR-502` | 중복 분석 방지(Short-Lock+Lease)·비동기 상태 관리 | `v1.1~v1.2` | [`CL-JOB-SQL-001`](modules/analysisjob/CL-JOB-SQL-001.md), [`CL-LNS-AIN-002`](modules/lens/CL-LNS-AIN-002.md), [`CL-LNS-AIN-003`](modules/lens/CL-LNS-AIN-003.md), [`CL-LNS-AOU-001`](modules/lens/CL-LNS-AOU-001.md), [`CL-LNS-APP-002`](modules/lens/CL-LNS-APP-002.md), [`CL-LNS-PIN-002`](modules/lens/CL-LNS-PIN-002.md), [`CL-LNS-POU-001`](modules/lens/CL-LNS-POU-001.md) |
| `NFR-01` | 응답 지연 (필터/Dry-Run p95 200ms / E2E 2.5s) | `v1.1` | [`CL-PPR-AIN-002`](modules/paper/CL-PPR-AIN-002.md), [`CL-PPR-AOU-001`](modules/paper/CL-PPR-AOU-001.md), [`CL-PPR-APP-001`](modules/paper/CL-PPR-APP-001.md), [`CL-PPR-DOM-008`](modules/paper/CL-PPR-DOM-008.md), [`CL-PPR-PIN-001`](modules/paper/CL-PPR-PIN-001.md), [`CL-PPR-POU-001`](modules/paper/CL-PPR-POU-001.md), [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
| `NFR-02` | 응답 지연 (3홉 트리 p95 500ms / 캐시 50ms) | `v1.1` | [`CL-TRE-SQL-001`](modules/dependencytree/CL-TRE-SQL-001.md) |
| `NFR-03` | 비용·호출 안전성 (429 0건, 일 \$0.95 하드캡) | `v1.1` | [`CL-ING-AOU-001`](modules/ingestion/CL-ING-AOU-001.md), [`CL-ING-AOU-002`](modules/ingestion/CL-ING-AOU-002.md), [`CL-ING-CFG-001`](modules/ingestion/CL-ING-CFG-001.md), [`CL-ING-DOM-002`](modules/ingestion/CL-ING-DOM-002.md), [`CL-ING-POU-002`](modules/ingestion/CL-ING-POU-002.md), [`CL-JOB-SQL-001`](modules/analysisjob/CL-JOB-SQL-001.md), [`CL-LNS-AOU-001`](modules/lens/CL-LNS-AOU-001.md), [`CL-LNS-AOU-002`](modules/lens/CL-LNS-AOU-002.md), [`CL-LNS-APP-002`](modules/lens/CL-LNS-APP-002.md), [`CL-LNS-POU-003`](modules/lens/CL-LNS-POU-003.md), [`CL-SHR-CFG-003`](modules/shared/CL-SHR-CFG-003.md) |
| `NFR-04` | 정합성·환각 방어 (0건율 0%, 검증률 100%) | `v1.1~v1.2` | [`CL-LNS-DOM-002`](modules/lens/CL-LNS-DOM-002.md), [`CL-LNS-DOM-004`](modules/lens/CL-LNS-DOM-004.md), [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md) |
| `NFR-05` | 장애 격리·가용성 (20% 장애 시 99%+) | `v1.2` | [`CL-JOB-SQL-001`](modules/analysisjob/CL-JOB-SQL-001.md), [`CL-LNS-AOU-002`](modules/lens/CL-LNS-AOU-002.md), [`CL-SHR-AIN-001`](modules/shared/CL-SHR-AIN-001.md) |
| `NFR-06` | 관측성·진화 추적 (메트릭 + ADR + 거버넌스) | `Phase 0~v2.0` | [`CL-LNS-DOM-003`](modules/lens/CL-LNS-DOM-003.md), [`CL-SHR-AIN-002`](modules/shared/CL-SHR-AIN-002.md), [`CL-SHR-AIN-003`](modules/shared/CL-SHR-AIN-003.md), [`CL-SHR-API-001`](modules/shared/CL-SHR-API-001.md), [`CL-SHR-CFG-003`](modules/shared/CL-SHR-CFG-003.md), [`CL-SHR-CMP-001`](modules/shared/CL-SHR-CMP-001.md), [`CL-SHR-HOK-001`](modules/shared/CL-SHR-HOK-001.md), [`CL-SHR-MDL-001`](modules/shared/CL-SHR-MDL-001.md) |
| `NFR-07` | 저작권 컴플라이언스 (OA 전용·단문 스니펫) | `v1.0~v1.2` | [`CL-ING-AOU-002`](modules/ingestion/CL-ING-AOU-002.md), [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md), [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
