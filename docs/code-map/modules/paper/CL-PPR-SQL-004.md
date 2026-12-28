---
id: CL-PPR-SQL-004
feature: paper
layer: migration
file: backend/src/main/resources/db/migration/V7__add_authors_redirects_and_sync_watermarks.sql
reqs: [FR-104, FR-404, NFR-08]
pattern: FlywayMigration
---

# CL-PPR-SQL-004 — `V7__add_authors_redirects_and_sync_watermarks.sql`

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `pgvector` 확장 카탈로그 안전 갱신 가드(구버전 → 이미지 기본 버전만 `UPDATE`, `1.0.0-pg16-trixie` 고정 볼륨 다운그레이드 오류 방지), `papers`의 증분 워터마크 보조 컬럼(`openalex_updated_date`, `metrics_synced_at`), `authors` / `paper_authors` 정규화 저자 모델, `paper_id_redirects`(OpenAlex `merged_ids`), `ingestion_sync_watermarks`(메타·지표·병합·삭제 분리 동기화) 스키마 생성.
- **비책임 (Does NOT Own):** S3 Parquet 추출, `COPY` 벌크 병합 실행, 저자 관점 궤적 LLM 분석 로직.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **확장 갱신 가드:** `pg_available_extensions`의 `installed_version < default_version` 조건일 때만 `ALTER EXTENSION vector UPDATE;`를 실행하므로 `1.0.0-pg16-trixie` 및 `0.8.4+` 볼륨에서 모두 멱등 동작한다.
- **제약 조건:** `paper_id_redirects`는 자기 참조 병합(`old_openalex_id <> canonical_openalex_id`)을 금지하고, `ingestion_sync_watermarks.watermark_type`은 `METADATA`, `METRICS_ONLY`, `MERGED_IDS`, `DELETED_IDS` 4종만 허용한다.
- **인덱스:** `idx_paper_authors_author_id (author_id, paper_id)` 및 `idx_paper_id_redirects_canonical (canonical_openalex_id)`.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- OpenAlex 일일 지표(`fwci`, `cited_by_percentile_year`)가 `updated_date`를 갱신하지 않는 도메인 함정을 스키마 수준에서 방어하기 위해 `METADATA`와 `METRICS_ONLY` 워터마크를 분리하고, `AUTHOR_TRAJECTORY`(`FR-404`)를 위한 정규화 저자 관계를 선행 확보한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-SQL-003` 이후 실행되며, `scripts/etl/load_postgres_copy.sh` 및 `merge_staging.sql`이 4개 신규 테이블과 `papers` 증분 컬럼에 멱등 적재를 수행한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Flyway 마이그레이션은 적용 후 변경하지 않는다. `halfvec(768)` 표현식 인덱스 및 Materialized View는 비-트랜잭션 실행이 필요한 `V8__...` 마이그레이션으로 분리하며, `pgvector 1.0`에서는 `hnsw.iterative_scan` 기본값이 `strict_order`이므로 `relaxed_order` 명시가 필수다.

## 6. 변경 이력 (Change Log)
- `2026-12-24`: `v2.1-alpha (Stage 1)` `pgvector` 안전 갱신 가드(`1.0.0-pg16-trixie` 고정) 및 저자·병합 리다이렉트·증분 워터마크 스키마 최초 추가 (`FR-104`, `FR-404`, `NFR-08`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-SQL-004`
- **소스 파일:** [`backend/src/main/resources/db/migration/V7__add_authors_redirects_and_sync_watermarks.sql`](../../../../backend/src/main/resources/db/migration/V7__add_authors_redirects_and_sync_watermarks.sql) (`81줄`, `sql`)
- **Bounded Context / Layer:** `paper` / `migration`
- **요구사항:** `FR-104`, `FR-404`, `NFR-08`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-SQL-003`](CL-PPR-SQL-003.md) — pgvector 확장, 768차원 임베딩 컬럼 및 동료심사 전용 Partial HNSW 인덱스 추가 (`paper/migration`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-SQL-002`](../lens/CL-LNS-SQL-002.md) — 다중 논문 Diff Lens(lens_comparisons) 및 저자 관점 진화 궤적(author_trajectories) 테이블 생성 (`lens/migration`)
- [`CL-PPR-SQL-005`](CL-PPR-SQL-005.md) — 비-트랜잭션 halfvec(768) HNSW 컷오버, FORWARD 역방향 Top-M 인덱스, 패싯·허브 Materialized View 생성 (`paper/migration`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — 공유 DB 테이블 `papers` (`filterassist/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-ING-AOU-016`](../ingestion/CL-ING-AOU-016.md) — 공유 DB 테이블 `authors` (`ingestion/adapter-out`)
- [`CL-ING-AOU-016`](../ingestion/CL-ING-AOU-016.md) — 공유 DB 테이블 `paper_authors` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `paper_authors` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — 공유 DB 테이블 `papers` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `authors` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `paper_authors` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-002`](CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
