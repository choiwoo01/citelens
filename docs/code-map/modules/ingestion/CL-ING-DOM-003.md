---
id: CL-ING-DOM-003
feature: ingestion
layer: domain
file: backend/src/main/java/com/citelens/ingestion/domain/SeedCatalog.java
reqs: [FR-102, FR-501]
pattern: ValueObject
---

# CL-ING-DOM-003 — `SeedCatalog`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `seed-60-papers.json`의 분야별 대표 arXiv ID 목록을 불변으로 보관하고, 요청된 분야 목록과 상한(`1..60`)에 따라 중복 제거된 시드 ID 목록을 해석한다.
- **비책임 (Does NOT Own):** JSON 파일 로딩, 외부 OpenAlex HTTP 호출, DB 적재.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `MAX_SEED_LIMIT = 60`.
- `resolve(requestedDomains, limit)`: 알 수 없는 분야명이나 범위 밖 `limit` 입력 시 `IllegalArgumentException` 발생.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- 순수 Java 21 불변 `record`로 REST 어댑터와 CLI 어댑터가 동일한 시드 검증 로직을 공유한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-ING-CFG-001`(`IngestionConfig`)이 클래스패스 JSON에서 생성하고 `CL-ING-AIN-002`/`CL-ING-AIN-003`이 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 시드 총량이 60편을 초과할 경우 `MAX_SEED_LIMIT`과 `SeedIngestionController` 검증 한도를 함께 조정한다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: 수동 실논문 시드 적재용 최초 작성 (`FR-102`, `FR-501`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-DOM-003`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/domain/SeedCatalog.java`](../../../../backend/src/main/java/com/citelens/ingestion/domain/SeedCatalog.java) (`92줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `domain`
- **요구사항:** `FR-102`, `FR-501`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AIN-002`](CL-ING-AIN-002.md) — seed-60-papers.json 또는 사용자 지정 arXiv ID 수동 적재 트리거 REST 컨트롤러 (`ingestion/adapter-in`)
- [`CL-ING-AIN-003`](CL-ING-AIN-003.md) — --citelens.cli.ingest-seed=true 단발 CLI 시드 적재 ApplicationRunner (`ingestion/adapter-in`)
- [`CL-ING-CFG-001`](CL-ING-CFG-001.md) — 학술 API RestClient, 공유 S2 CircuitBreaker/Bulkhead, 일일 예산 추적기 및 seed-60-papers.json 빈 등록 (`ingestion/config`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java)
<!-- AUTO-INDEX:END -->
