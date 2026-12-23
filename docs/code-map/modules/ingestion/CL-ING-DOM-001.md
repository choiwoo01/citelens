---
id: CL-ING-DOM-001
feature: ingestion
layer: domain
file: backend/src/main/java/com/citelens/ingestion/domain/IngestionSummary.java
reqs: [FR-102, FR-501]
pattern: ValueObject
---

# CL-ING-DOM-001 — `IngestionSummary`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 시드 적재 배치 실행 결과 요약 불변 record.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/ingestion/domain/IngestionSummary.java`
- **패턴 / 계층:** `ValueObject` (`ingestion` / `domain`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `ValueObject` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-ING-DOM-001`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-102, FR-501`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-DOM-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/domain/IngestionSummary.java`](../../../../backend/src/main/java/com/citelens/ingestion/domain/IngestionSummary.java) (`18줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `domain`
- **요구사항:** `FR-102`, `FR-501`

### 정방향 의존 문서 (`depends_on`)
- 없음 (`none`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AIN-001`](CL-ING-AIN-001.md) — 수동 시드 적재 REST 응답 불변 record DTO 및 명시적 Mapper (`ingestion/adapter-in`)
- [`CL-ING-AIN-002`](CL-ING-AIN-002.md) — seed-60-papers.json 또는 사용자 지정 arXiv ID 수동 적재 트리거 REST 컨트롤러 (`ingestion/adapter-in`)
- [`CL-ING-AIN-003`](CL-ING-AIN-003.md) — --citelens.cli.ingest-seed=true 단발 CLI 시드 적재 ApplicationRunner (`ingestion/adapter-in`)
- [`CL-ING-APP-001`](CL-ING-APP-001.md) — Snowball 역방향 확장(Batch Coalescing) 및 Hub-and-Spoke 보강 적재 핸들러 (`ingestion/application`)
- [`CL-ING-PIN-001`](CL-ING-PIN-001.md) — Snowball 시드 코퍼스 역방향 적재 유스케이스 포트 (`ingestion/port-in`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/SeedIngestionEndpointIntegrationTest.java)
<!-- AUTO-INDEX:END -->
