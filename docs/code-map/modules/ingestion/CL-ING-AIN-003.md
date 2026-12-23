---
id: CL-ING-AIN-003
feature: ingestion
layer: adapter-in
file: backend/src/main/java/com/citelens/ingestion/adapter/in/cli/SeedIngestionCliRunner.java
reqs: [FR-102, FR-501]
pattern: CliRunner
---

# CL-ING-AIN-003 — `SeedIngestionCliRunner`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `--citelens.cli.ingest-seed=true` 옵션 지정 시에만 활성화되는 단발 CLI 시드 적재 진입점.
- **비책임 (Does NOT Own):** HTTP 서버 구동, 시드 적재 내부 파이프라인 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 옵션: `--citelens.cli.seed-domains`, `--citelens.cli.seed-limit`(기본 `60`), `--citelens.cli.seed-hops`(기본 `1`), `--citelens.cli.seed-max-refs`(기본 `10`).
- `--spring.main.web-application-type=none`과 함께 실행하면 포트 충돌 없이 적재 완료 후 프로세스가 종료된다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `@ConditionalOnProperty`로 평상시 웹 서버 기동 시 빈 등록을 비활성화하고, `CL-ING-PIN-001` 포트를 REST 어댑터와 동일하게 재사용한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-ING-DOM-003`(`SeedCatalog`) 및 `CL-ING-PIN-001`(`IngestSeedCorpusUseCase`)에 의존한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 일반 웹 기동에 영향을 주지 않도록 `@ConditionalOnProperty` 조건을 절대 제거하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 단발 CLI 시드 적재 러너 최초 작성 (`FR-102`, `FR-501`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AIN-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/in/cli/SeedIngestionCliRunner.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/in/cli/SeedIngestionCliRunner.java) (`82줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-in`
- **요구사항:** `FR-102`, `FR-501`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-DOM-001`](CL-ING-DOM-001.md) — 시드 적재 배치 실행 결과 요약 불변 record (`ingestion/domain`, `code_import`)
- [`CL-ING-DOM-003`](CL-ING-DOM-003.md) — seed-60-papers.json 기반 분야별 arXiv ID 시드 카탈로그 및 선택 해석기 (`ingestion/domain`, `code_import`)
- [`CL-ING-PIN-001`](CL-ING-PIN-001.md) — Snowball 시드 코퍼스 역방향 적재 유스케이스 포트 (`ingestion/port-in`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java)
<!-- AUTO-INDEX:END -->
