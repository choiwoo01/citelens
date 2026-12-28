---
id: CL-ING-POU-002
feature: ingestion
layer: port-out
file: backend/src/main/java/com/citelens/ingestion/application/port/out/BulkPaperUpsertPort.java
reqs: [FR-102, NFR-03]
pattern: OutboundPort
---

# CL-ING-POU-002 — `BulkPaperUpsertPort`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** JDBC Batch 멱등 Upsert 영속화 포트.
- **비책임 (Does NOT Own):** 타 계층·타 Bounded Context의 영속성·UI·외부 프로토콜 세부 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **소스 파일:** `backend/src/main/java/com/citelens/ingestion/application/port/out/BulkPaperUpsertPort.java`
- **패턴 / 계층:** `OutboundPort` (`ingestion` / `port-out`)
- **불변식:** 생성자/컴팩트 생성자 검증 및 `@citelens-*` 의존성 선언 일치 유지.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `OutboundPort` 패턴으로 파일 응집도를 높이고 변경 폭발 반경(Blast Radius)을 단일 책임 파일로 격리했다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 하단 `AUTO-INDEX` 블록에 실제 코드 `import`, 선언 의존성, 역참조 호출자(`used_by`), 크로스스택 링크, 연관 테스트가 자동 주입된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- 수정 전 `query_index.py --impact CL-ING-POU-002`로 직·간접 영향 범위를 확인하고, 의존성 변경 시 `@citelens-depends-on`과 `index_codebase.py --sync`를 함께 수행한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: `v1.0` 핵심 기능 구현 최초 작성 (`FR-102, NFR-03`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-POU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/application/port/out/BulkPaperUpsertPort.java`](../../../../backend/src/main/java/com/citelens/ingestion/application/port/out/BulkPaperUpsertPort.java) (`24줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `port-out`
- **요구사항:** `FR-102`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-001`](CL-ING-AOU-001.md) — 다중 행 INSERT ... RETURNING, 단건 Advisory Lock 직렬화, 대소문자 무관 병합 멱등 Upsert 어댑터 (`ingestion/adapter-out`)
- [`CL-ING-APP-001`](CL-ING-APP-001.md) — Snowball 역방향 확장(Batch Coalescing) 및 Hub-and-Spoke 보강 적재 핸들러 (`ingestion/application`)
- [`CL-ING-APP-003`](CL-ING-APP-003.md) — SSRF 검증·멱등 조회·OpenAlex/arXiv 단건 수집·식별자 일치 검증·보강·임베딩 생성 핸들러 (`ingestion/application`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- [`backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java`](../../../../backend/src/test/java/com/citelens/ingestion/IngestionAndExp06IntegrationTest.java)
<!-- AUTO-INDEX:END -->
