---
id: CL-ING-AIN-002
feature: ingestion
layer: adapter-in
file: backend/src/main/java/com/citelens/ingestion/adapter/in/web/SeedIngestionController.java
reqs: [FR-102, FR-501]
pattern: RestController
---

# CL-ING-AIN-002 — `SeedIngestionController`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `POST /api/v1/admin/ingest/seed` 요청 수신, `MANUAL_INGESTION_ENABLED` 토글 가드(`403`), 시드 목록 검증 후 `IngestSeedCorpusUseCase` 위임.
- **비책임 (Does NOT Own):** OpenAlex/DBLP/S2/Europe PMC 호출, DB Upsert, 트랜잭션 경계 관리.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **엔드포인트:** `POST /api/v1/admin/ingest/seed` (`SeedIngestionRequestDto` 선택 바디).
- `properties.ingestion().manualTriggerEnabled()`가 `false`이면 `DomainException(ErrorCode.FORBIDDEN)`(`403`)을 반환한다(Cloud Run 기본 비활성).
- 기본값: `limit=60`, `maxHops=1`, `maxRefsPerPaper=10`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 얇은 `adapter-in` 컨트롤러로서 `port-in`(`IngestSeedCorpusUseCase`)과 도메인(`SeedCatalog`)에만 의존한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-ING-PIN-001`을 호출하고 `CL-ING-AIN-001`로 응답하며, `scripts/ingest-seed.sh`에서 호출된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `@Transactional`을 선언하지 않는다. `MANUAL_INGESTION_ENABLED` 운영 기본값(`false`)을 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 수동 시드 적재 REST 컨트롤러 최초 작성 (`FR-102`, `FR-501`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AIN-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/in/web/SeedIngestionController.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/in/web/SeedIngestionController.java) (`96줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-in`
- **요구사항:** `FR-102`, `FR-501`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-AIN-001`](CL-ING-AIN-001.md) — 수동 시드 적재 REST 응답 불변 record DTO 및 명시적 Mapper (`ingestion/adapter-in`, `declared`)
- [`CL-ING-DOM-001`](CL-ING-DOM-001.md) — 시드 적재 배치 실행 결과 요약 불변 record (`ingestion/domain`, `code_import`)
- [`CL-ING-DOM-003`](CL-ING-DOM-003.md) — seed-60-papers.json 기반 분야별 arXiv ID 시드 카탈로그 및 선택 해석기 (`ingestion/domain`, `code_import`)
- [`CL-ING-PIN-001`](CL-ING-PIN-001.md) — Snowball 시드 코퍼스 역방향 적재 유스케이스 포트 (`ingestion/port-in`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-002`](../shared/CL-SHR-DOM-002.md) — 도메인 공통 오류 코드 및 HTTP 상태 정수 매핑 열거형 (`shared/domain`, `code_import`)
- [`CL-SHR-DOM-003`](../shared/CL-SHR-DOM-003.md) — ErrorCode를 보유하는 도메인 공통 런타임 예외 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java)
<!-- AUTO-INDEX:END -->
