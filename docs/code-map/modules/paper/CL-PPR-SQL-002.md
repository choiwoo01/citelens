---
id: CL-PPR-SQL-002
feature: paper
layer: migration
file: backend/src/main/resources/db/migration/V5__add_domain_profiles_peer_review_and_integrity.sql
reqs: [FR-101, FR-102, FR-302, FR-401, NFR-01, NFR-04]
pattern: FlywayMigration
---

# CL-PPR-SQL-002 — `V5__add_domain_profiles_peer_review_and_integrity.sql`

## 1. 책임과 비책임 경계
- **책임:** `papers` 테이블에 분야 프로파일·Topics·문서유형·동료심사 다중 신호 상태(`review_status`)·철회 사유·`fwci`·`trust_signals` 컬럼과 동료심사 전용 부분 인덱스 5종을 추가하고, `paper_external_ids.id_type`에 `DBLP`/`PMID`/`PMCID`를 확장한다.
- **비책임:** 기존 `V1~V4` 스키마 변경 및 애플리케이션 레벨 판정 규칙(`CL-PPR-DOM-017` 담당).

## 2. 공개 계약 및 불변식
- `domain_profile`: `CS_AI | BIOMED_HEALTH | GENERAL`
- `review_status`: `VERIFIED_HIGH | PEER_REVIEWED | CONCERN_FLAGGED | PREPRINT | RETRACTED | EXCLUDED_NOISE`
- 부분 인덱스: `idx_papers_peer_reviewed_profile_fwci`, `idx_papers_peer_reviewed_tier_accel`, `idx_papers_peer_reviewed_fts`, `idx_papers_integrity_alerts` + `idx_papers_topics`.

## 3. 적용 OOP 패턴 및 선택 근거
- 프리프린트 물리 삭제 대신 Soft Classification + PostgreSQL Partial Index(`ADR-008`)로 인용 그래프 연결성과 기본 검색 성능을 동시에 확보한다.

## 4. 연관 컴포넌트 상호작용
- `CL-PPR-AOU-001`, `CL-ING-AOU-001`, `CL-ING-AOU-005`, `CL-LNS-AOU-001`이 신규 컬럼·인덱스를 참조한다.

## 5. 수정 시 에이전트 주의사항
- `V5` 배포 후 수정 금지(후속 변경은 `V6` 이상으로 추가). 생성 컬럼 `search_vector`에는 non-IMMUTABLE 함수(`array_to_string`)를 섞지 않는다.

## 6. 변경 이력
- `2026-12-23`: Stage A 최초 작성 (`ADR-007`, `ADR-008`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-PPR-SQL-002`
- **소스 파일:** [`backend/src/main/resources/db/migration/V5__add_domain_profiles_peer_review_and_integrity.sql`](../../../../backend/src/main/resources/db/migration/V5__add_domain_profiles_peer_review_and_integrity.sql) (`60줄`, `sql`)
- **Bounded Context / Layer:** `paper` / `migration`
- **요구사항:** `FR-101`, `FR-102`, `FR-302`, `FR-401`, `NFR-01`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-SQL-001`](CL-PPR-SQL-001.md) — pg_trgm 확장 및 papers, paper_external_ids 초기 스키마와 검색·필터 인덱스 생성 (`paper/migration`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-PPR-SQL-003`](CL-PPR-SQL-003.md) — pgvector 확장, 768차원 임베딩 컬럼 및 동료심사 전용 Partial HNSW 인덱스 추가 (`paper/migration`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — 공유 DB 테이블 `papers` (`filterassist/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-ING-AOU-014`](../ingestion/CL-ING-AOU-014.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `paper_external_ids` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — 공유 DB 테이블 `papers` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `paper_external_ids` (`lens/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](CL-PPR-SQL-001.md) — 공유 DB 테이블 `paper_external_ids` (`paper/migration`)
- [`CL-PPR-SQL-001`](CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-SQL-002`](../dependencytree/CL-TRE-SQL-002.md) — 공유 DB 테이블 `paper_external_ids` (`dependencytree/migration`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
