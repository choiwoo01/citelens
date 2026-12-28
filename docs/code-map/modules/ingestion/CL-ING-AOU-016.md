---
id: CL-ING-AOU-016
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/PaperAuthorBatchUpsertHelper.java
reqs: [FR-103, FR-404]
pattern: JdbcBatchHelper
---

# CL-ING-AOU-016 — `authors` 및 `paper_authors` 배치 Upsert 영속 헬퍼

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `authors` 및 `paper_authors` 배치 Upsert 영속 헬퍼
- **비책임 (Does NOT Own):** 논문 본문/인용 엣지 Upsert

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `void upsertAuthors(List<PaperDraftLink> links)`
- **불변식 (Invariants):** `ON CONFLICT (openalex_author_id)` 및 `(paper_id, author_id)` 멱등 갱신.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** JdbcBatchHelper
- **선택 이유:** `JdbcBulkPaperUpsertAdapter` 250줄 상한을 지키면서 `FR-404` 저자 관계를 실시간·시드 적재 시 자동 축적한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-103, FR-404)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-016`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/PaperAuthorBatchUpsertHelper.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/PaperAuthorBatchUpsertHelper.java) (`136줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-103`, `FR-404`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-021`](../paper/CL-PPR-DOM-021.md) — OpenAlex 저자 메타데이터 및 논문 내 저자 순번 정규화 불변 값 객체 (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-001`](CL-ING-AOU-001.md) — 다중 행 INSERT ... RETURNING, 단건 Advisory Lock 직렬화, 대소문자 무관 병합 멱등 Upsert 어댑터 (`ingestion/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-ING-AOU-019`](CL-ING-AOU-019.md) — 공유 DB 테이블 `paper_authors` (`ingestion/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `authors` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `paper_authors` (`lens/adapter-out`)
- [`CL-PPR-SQL-004`](../paper/CL-PPR-SQL-004.md) — 공유 DB 테이블 `authors` (`paper/migration`)
- [`CL-PPR-SQL-004`](../paper/CL-PPR-SQL-004.md) — 공유 DB 테이블 `paper_authors` (`paper/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
