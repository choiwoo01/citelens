---
id: CL-ING-AOU-005
feature: ingestion
layer: adapter-out
file: backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/PaperSqlBatchBinder.java
reqs: [FR-102, NFR-03]
pattern: SqlBatchBinder
---

# CL-ING-AOU-005 — `PaperSqlBatchBinder`

## 1. 책임과 비책임 경계
- **책임:** 다중 행 `INSERT INTO papers (...) VALUES (...), (...) RETURNING id` SQL 생성, 27개 INSERT/23개 UPDATE 바인딩, `trust_signals` JSONB 직렬화 및 청크 분할을 담당한다.
- **비책임:** 트랜잭션 관리 및 별칭/인용 간선 병합(`CL-ING-AOU-001` 담당).

## 2. 공개 계약 및 불변식
- `buildMultiRowInsertSql(int rowCount)`, `bindInsertRow(...)`, `bindUpdateRow(...)`, `partition(...)`.

## 3. 적용 OOP 패턴 및 선택 근거
- `JdbcBulkPaperUpsertAdapter`의 250줄 상한을 준수하면서 SQL 바인딩 책임을 분리하고, `F-10`의 단건 `RETURNING id` 왕복 병목을 제거한다.

## 4. 연관 컴포넌트 상호작용
- `CL-ING-AOU-001`이 신규 청크(200행) 삽입 및 기존 행 갱신 시 호출한다.

## 5. 수정 시 에이전트 주의사항
- `V5+` 컬럼 추가 시 `INSERT_COLUMNS`, `ROW_PLACEHOLDERS`, `bindInsertRow`, `bindUpdateRow`의 `?` 개수를 정확히 1:1 일치시킨다.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성 (`F-10` 해결, `EXP-06`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-ING-AOU-005`
- **소스 파일:** [`backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/PaperSqlBatchBinder.java`](../../../../backend/src/main/java/com/citelens/ingestion/adapter/out/persistence/PaperSqlBatchBinder.java) (`143줄`, `java`)
- **Bounded Context / Layer:** `ingestion` / `adapter-out`
- **요구사항:** `FR-102`, `NFR-03`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-011`](../paper/CL-PPR-DOM-011.md) — 외부 학술 소스에서 정규화된 논문 적재 초안 record (신뢰성 메타데이터 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-016`](../paper/CL-PPR-DOM-016.md) — 분야 프로파일·Topics·문서유형·동료심사 상태·FWCI 통합 메타데이터 record (`paper/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-ING-AOU-001`](CL-ING-AOU-001.md) — 다중 행 INSERT ... RETURNING, 단건 Advisory Lock 직렬화, 대소문자 무관 병합 멱등 Upsert 어댑터 (`ingestion/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
