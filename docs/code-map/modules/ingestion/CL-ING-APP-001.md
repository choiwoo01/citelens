---
id: CL-ING-APP-001
feature: ingestion
layer: application
file: backend/src/main/java/com/citelens/ingestion/application/service/IngestSeedCorpusHandler.java
reqs: [FR-102, FR-501]
pattern: UseCaseHandler
---

# CL-ING-APP-001 — `IngestSeedCorpusHandler`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Snowball 역방향 확장(Batch Coalescing) 시드 적재 유스케이스 핸들러.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/ingestion/application/service/IngestSeedCorpusHandler.java`
- **패턴 / 계층:** `UseCaseHandler` (`ingestion` / `application`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `UseCaseHandler` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-ING-APP-001`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-102, FR-501`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-APP-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/service/IngestSeedCorpusHandler.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/service/IngestSeedCorpusHandler.java) (`131줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `application`
- **요구사항:** `FR-102`, `FR-501`

### 정방향 의존 문서 (`depends_on`)
- [`CL-ING-DOM-001`](CL-ING-DOM-001.md) — 시드 적재 배치 실행 결과 요약 불변 record (`ingestion/domain`, `code_import`)
- [`CL-ING-PIN-001`](CL-ING-PIN-001.md) — Snowball 시드 코퍼스 역방향 적재 유스케이스 포트 (`ingestion/port-in`, `code_import`)
- [`CL-ING-POU-001`](CL-ING-POU-001.md) — 외부 학술 API 배치 조회 반부패 계층(ACL) 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-002`](CL-ING-POU-002.md) — JDBC Batch 멱등 Upsert 영속화 포트 (`ingestion/port-out`, `code_import`)
- [`CL-ING-POU-003`](CL-ING-POU-003.md) — Hub-and-Spoke 분야별·신뢰성 보강(Enrichment) 어댑터 전략 포트 (`ingestion/port-out`, `code_import`)
- [`CL-PPR-DOM-003`](../paper/CL-PPR-DOM-003.md) — 외부 학술 식별자 유형(DOI, ARXIV, OPENALEX, S2, DBLP, PMID, PMCID) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
