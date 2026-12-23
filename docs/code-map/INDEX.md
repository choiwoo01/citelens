# CiteLens 코드 맵 인덱스 (`INDEX.md`)

> 자동 생성 파일입니다. 직접 수정하지 말고 `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync`를 실행하세요.

## 1. 현황 요약

| 지표 | 값 |
| --- | --- |
| 등록 컴포넌트 수 | `21` |
| 활성 Feature (Bounded Context) 수 | `5` |
| 정방향/크로스스택 의존 엣지 수 | `15` |
| 공유 DB 테이블 / REST 엔드포인트 | `6` / `1` |
| 감지된 테스트 파일 수 | `7` |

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

### Feature: `lens` (2)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-LNS-MDL-001` | `model` | `Model` | 저자 관점 5축 및 원문 문장 근거 검증 응답 타입 정의 | [`lensTypes.ts`](../../frontend/src/features/lens/model/lensTypes.ts) | [문서](modules/lens/CL-LNS-MDL-001.md) | `0` |
| `CL-LNS-SQL-001` | `migration` | `SQL Migration` | paper_lenses 5축 저자 관점 JSONB 및 prompt_version 버전 관리 스키마 생성 | [`V3__init_paper_lenses.sql`](../../backend/src/main/resources/db/migration/V3__init_paper_lenses.sql) | [문서](modules/lens/CL-LNS-SQL-001.md) | `0` |

### Feature: `paper` (2)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-PPR-MDL-001` | `model` | `Model` | 논문 검색·요약 응답 및 정렬/학회 등급 도메인 타입 정의 | [`paperTypes.ts`](../../frontend/src/features/paper/model/paperTypes.ts) | [문서](modules/paper/CL-PPR-MDL-001.md) | `1` |
| `CL-PPR-SQL-001` | `migration` | `SQL Migration` | pg_trgm 확장 및 papers, paper_external_ids 초기 스키마와 검색·필터 인덱스 생성 | [`V1__init_extensions_and_papers.sql`](../../backend/src/main/resources/db/migration/V1__init_extensions_and_papers.sql) | [문서](modules/paper/CL-PPR-SQL-001.md) | `3` |

### Feature: `shared` (14)

| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |
| --- | --- | --- | --- | --- | --- | --- |
| `CL-SHR-AIN-001` | `adapter-in` | `ProblemDetailAdvice` | RFC 7807 ProblemDetail 전역 예외 응답 변환기 | [`GlobalProblemExceptionHandler.java`](../../backend/src/main/java/com/citelens/shared/adapter/in/web/GlobalProblemExceptionHandler.java) | [문서](modules/shared/CL-SHR-AIN-001.md) | `0` |
| `CL-SHR-AIN-002` | `adapter-in` | `RestController` | 런타임 LLM·프롬프트 버전 메타 정보 조회 REST 컨트롤러 | [`SystemMetaController.java`](../../backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaController.java) | [문서](modules/shared/CL-SHR-AIN-002.md) | `0` |
| `CL-SHR-AIN-003` | `adapter-in` | `ResponseDtoRecord` | 시스템 메타 정보 REST 응답 불변 record | [`SystemMetaResponse.java`](../../backend/src/main/java/com/citelens/shared/adapter/in/web/SystemMetaResponse.java) | [문서](modules/shared/CL-SHR-AIN-003.md) | `1` |
| `CL-SHR-API-001` | `api` | `ApiClient` | RFC 7807 오류 파싱 포함 타입 안전 HTTP 클라이언트 및 시스템 메타 조회 | [`httpClient.ts`](../../frontend/src/shared/api/httpClient.ts) | [문서](modules/shared/CL-SHR-API-001.md) | `1` |
| `CL-SHR-CFG-001` | `config` | `BootstrapConfig` | CiteLens Spring Boot 3.3+ 애플리케이션 진입점 | [`CiteLensApplication.java`](../../backend/src/main/java/com/citelens/shared/config/CiteLensApplication.java) | [문서](modules/shared/CL-SHR-CFG-001.md) | `0` |
| `CL-SHR-CFG-002` | `config` | `BeanConfig` | 결정론적 테스트를 위한 UTC Clock 빈 등록 | [`ClockConfig.java`](../../backend/src/main/java/com/citelens/shared/config/ClockConfig.java) | [문서](modules/shared/CL-SHR-CFG-002.md) | `0` |
| `CL-SHR-CFG-003` | `config` | `ConfigPropertiesRecord` | Gemini, 프롬프트 버전, Dry-Run 및 학술 API 외부 설정 불변 record | [`CiteLensRuntimeProperties.java`](../../backend/src/main/java/com/citelens/shared/config/CiteLensRuntimeProperties.java) | [문서](modules/shared/CL-SHR-CFG-003.md) | `1` |
| `CL-SHR-CFG-004` | `config` | `BootstrapEntry` | React 18 애플리케이션 루트 마운트 진입점 | [`main.tsx`](../../frontend/src/main.tsx) | [문서](modules/shared/CL-SHR-CFG-004.md) | `0` |
| `CL-SHR-CMP-001` | `components` | `PresentationalComponent` | CiteLens v1.0 초기 셸 및 백엔드 런타임 메타 상태 표시 컴포넌트 | [`App.tsx`](../../frontend/src/App.tsx) | [문서](modules/shared/CL-SHR-CMP-001.md) | `1` |
| `CL-SHR-DOM-001` | `domain` | `ValueObject` | 정규화 논문 식별자(양수 long) 불변 값 객체 | [`PaperId.java`](../../backend/src/main/java/com/citelens/shared/domain/PaperId.java) | [문서](modules/shared/CL-SHR-DOM-001.md) | `0` |
| `CL-SHR-DOM-002` | `domain` | `ErrorCatalog` | 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 | [`ErrorCode.java`](../../backend/src/main/java/com/citelens/shared/domain/ErrorCode.java) | [문서](modules/shared/CL-SHR-DOM-002.md) | `2` |
| `CL-SHR-DOM-003` | `domain` | `DomainException` | ErrorCode를 보유하는 도메인 공통 런타임 예외 | [`DomainException.java`](../../backend/src/main/java/com/citelens/shared/domain/DomainException.java) | [문서](modules/shared/CL-SHR-DOM-003.md) | `1` |
| `CL-SHR-HOK-001` | `hooks` | `DataHook` | 시스템 메타 정보 조회 상태(loading/data/error) 관리 React 훅 | [`useSystemMeta.ts`](../../frontend/src/shared/hooks/useSystemMeta.ts) | [문서](modules/shared/CL-SHR-HOK-001.md) | `1` |
| `CL-SHR-MDL-001` | `model` | `Model` | RFC 7807 ProblemDetail 및 시스템 메타 공용 타입 정의 | [`problemDetail.ts`](../../frontend/src/shared/model/problemDetail.ts) | [문서](modules/shared/CL-SHR-MDL-001.md) | `2` |

## 3. 요구사항(`FR`/`NFR`) 추적 매트릭스

| ID | 요구사항명 | 도입 버전 | 구현 컴포넌트 |
| --- | --- | --- | --- |
| `FR-101` | 연구자 고급 필터 검색 | `v1.0` | [`CL-PPR-MDL-001`](modules/paper/CL-PPR-MDL-001.md), [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
| `FR-102` | 시드 메타데이터 정규화 적재·병합 | `v1.0` | [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
| `FR-201` | 자연어 → 구조화 필터 프리셋 변환 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-202` | 고속 Dry-Run 미리보기 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-203` | 과소 결과(0건) 방지 조건 자동 완화 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-301` | 2단계 엣지 가중치 산정·가지치기 | `v1.1` | [`CL-TRE-MDL-001`](modules/dependencytree/CL-TRE-MDL-001.md), [`CL-TRE-SQL-001`](modules/dependencytree/CL-TRE-SQL-001.md) |
| `FR-302` | 사이클 제거·읽기 순서 트리 투영 | `v1.1` | [`CL-TRE-MDL-001`](modules/dependencytree/CL-TRE-MDL-001.md), [`CL-TRE-SQL-001`](modules/dependencytree/CL-TRE-SQL-001.md) |
| `FR-401` | 단일 논문 완결형 5축 저자 관점 추출 | `v1.0/v1.2/v2.0` | [`CL-LNS-MDL-001`](modules/lens/CL-LNS-MDL-001.md), [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md) |
| `FR-402` | 문장 ID 기반 원문 근거 검증·신뢰도 배지 | `v1.2` | [`CL-LNS-MDL-001`](modules/lens/CL-LNS-MDL-001.md), [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md) |
| `FR-501` | 외부 소스 중앙 Rate Limit·배치 병합·예산 통제 | `v1.1` | 미구현 (`Phase 0`) |
| `FR-502` | 중복 분석 방지(Short-Lock+Lease)·비동기 상태 관리 | `v1.1~v1.2` | [`CL-JOB-SQL-001`](modules/analysisjob/CL-JOB-SQL-001.md) |
| `NFR-01` | 응답 지연 (필터/Dry-Run p95 200ms / E2E 2.5s) | `v1.1` | [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
| `NFR-02` | 응답 지연 (3홉 트리 p95 500ms / 캐시 50ms) | `v1.1` | [`CL-TRE-SQL-001`](modules/dependencytree/CL-TRE-SQL-001.md) |
| `NFR-03` | 비용·호출 안전성 (429 0건, 일 \$0.95 하드캡) | `v1.1` | [`CL-JOB-SQL-001`](modules/analysisjob/CL-JOB-SQL-001.md), [`CL-SHR-CFG-003`](modules/shared/CL-SHR-CFG-003.md) |
| `NFR-04` | 정합성·환각 방어 (0건율 0%, 검증률 100%) | `v1.1~v1.2` | [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md) |
| `NFR-05` | 장애 격리·가용성 (20% 장애 시 99%+) | `v1.2` | [`CL-JOB-SQL-001`](modules/analysisjob/CL-JOB-SQL-001.md), [`CL-SHR-AIN-001`](modules/shared/CL-SHR-AIN-001.md) |
| `NFR-06` | 관측성·진화 추적 (메트릭 + ADR + 거버넌스) | `Phase 0~v2.0` | [`CL-SHR-AIN-002`](modules/shared/CL-SHR-AIN-002.md), [`CL-SHR-AIN-003`](modules/shared/CL-SHR-AIN-003.md), [`CL-SHR-API-001`](modules/shared/CL-SHR-API-001.md), [`CL-SHR-CFG-003`](modules/shared/CL-SHR-CFG-003.md), [`CL-SHR-CMP-001`](modules/shared/CL-SHR-CMP-001.md), [`CL-SHR-HOK-001`](modules/shared/CL-SHR-HOK-001.md), [`CL-SHR-MDL-001`](modules/shared/CL-SHR-MDL-001.md) |
| `NFR-07` | 저작권 컴플라이언스 (OA 전용·단문 스니펫) | `v1.0~v1.2` | [`CL-LNS-SQL-001`](modules/lens/CL-LNS-SQL-001.md), [`CL-PPR-SQL-001`](modules/paper/CL-PPR-SQL-001.md) |
