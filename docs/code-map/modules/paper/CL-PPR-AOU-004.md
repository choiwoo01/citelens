---
id: CL-PPR-AOU-004
feature: paper
layer: adapter-out
file: backend/src/main/java/com/citelens/paper/adapter/out/persistence/PaperFilterSqlBuilder.java
reqs: [FR-101, NFR-01]
pattern: SqlBuilderHelper
---

# CL-PPR-AOU-004 — `PaperFilterSqlBuilder`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `papers` 어휘 검색과 `pgvector` 벡터 검색에서 공통으로 사용하는 `SELECT` 컬럼, 무결성 필터(`review_status`), 메타데이터 `WHERE` 절, `ResultSet` 매핑 로직을 단일화한다.
- **비책임 (Does NOT Own):** Keyset 커서 조건, 벡터 거리 정렬, 외부 임베딩 API 호출.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- 텍스트 질의 조건(`appendTextQueryFilter`)과 메타데이터 조건(`appendMetadataFilters`)을 분리해 벡터 검색 시 어휘 불일치 논문이 탈락하지 않도록 보장한다.
- 모든 값은 `:param` 바인드 변수만 사용한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- `JdbcPaperSearchAdapter`와 `JdbcPaperVectorSearchAdapter` 간 중복 SQL을 합성(Composition) 헬퍼로 제거해 각 파일을 150줄 미만으로 유지한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-AOU-001`과 `CL-PPR-AOU-003`이 생성자 주입으로 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `appendIntegrityFilter` 기본 `review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')` 조건을 변경하면 `V5`/`V6` Partial Index 매칭이 깨진다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `Stage D (v2.0)` `JdbcPaperSearchAdapter` 공통 SQL 분리 신설 (`FR-101`, `EXP-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-AOU-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/paper/adapter/out/persistence/PaperFilterSqlBuilder.java`](../../../../backend/src/main/java/com/citelens/paper/adapter/out/persistence/PaperFilterSqlBuilder.java) (`137줄`, `java`)
- **Bounded Context / Layer:** `paper` / `adapter-out`
- **요구사항:** `FR-101`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-009`](CL-PPR-DOM-009.md) — 논문 고급 필터·분야 프로파일·동료심사 신뢰 조건 불변 record (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-010`](CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-012`](CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-013`](CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-AOU-001`](CL-PPR-AOU-001.md) — 동료심사 Partial Index·FWCI·Topics 및 Keyset 커서 기반 명시적 SQL 검색 어댑터 (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — pgvector Partial HNSW 코사인 거리 기반 Top-K 검색 및 임베딩 저장 어댑터 (`paper/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — 공유 DB 테이블 `papers` (`filterassist/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — 공유 DB 테이블 `papers` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-002`](CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
