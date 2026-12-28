---
id: CL-LNS-SQL-002
feature: lens
layer: migration
file: backend/src/main/resources/db/migration/V10__add_diff_lens_and_author_trajectory.sql
reqs: [FR-403, FR-404, NFR-04, NFR-07]
pattern: SqlMigration
---

# CL-LNS-SQL-002 — `lens_comparisons` 및 `author_trajectories` 스키마·길이·해시 체크 제약·인덱스 생성

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `lens_comparisons` 및 `author_trajectories` 스키마·길이·해시 체크 제약·인덱스 생성
- **비책임 (Does NOT Own):** 기존 `paper_lenses` 및 `authors`/`paper_authors` 구조 변경

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `lens_comparisons` (`comparison_hash UNIQUE`, `paper_ids` 2~5), `author_trajectories` (`UNIQUE(openalex_author_id, schema_version, prompt_version)`, `paper_ids` 2~6)
- **불변식 (Invariants):** SHA-256 64자리 소문자 hex, JSONB object 타입 및 `octet_length <= 32768` 강제.
- **실패 / 예외 정책:** 도메인 정책 위반 시 `DomainException(ErrorCode)` 또는 안전한 빈 Optional/false로 변환하며 내부 민감 정보(IP·스택 등)를 노출하지 않는다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** Declarative SQL Migration
- **선택 이유:** 비-트랜잭션 DDL 없이 기본 Flyway 트랜잭션으로 안전하게 스키마 불변식을 DB 수준에 고정한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 정확한 입출력 및 호출 그래프는 하단 `AUTO-INDEX` 블록의 양방향 링크를 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- Java 250줄 상한, `domain/` 순수 Java 21, 외부 I/O 트랜잭션 분리 및 타 Feature 내부(`adapter`/`service`/`port.out`) 참조 금지 규칙을 유지한다.
- 계약 변경 시 `docs/api/openapi.yaml`과 `Testcontainers`/`WireMock` 회귀 테스트를 동시 갱신한다.

## 6. 변경 이력 (Change Log)
- `2026-12-28`: `Stage 4 (v2.3)` 최초 작성 (FR-403, FR-404, NFR-04, NFR-07)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-SQL-002`
- **소스 파일:** [`backend/src/main/resources/db/migration/V10__add_diff_lens_and_author_trajectory.sql`](../../../../backend/src/main/resources/db/migration/V10__add_diff_lens_and_author_trajectory.sql) (`59줄`, `sql`)
- **Bounded Context / Layer:** `lens` / `migration`
- **요구사항:** `FR-403`, `FR-404`, `NFR-04`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-LNS-SQL-001`](CL-LNS-SQL-001.md) — paper_lenses 5축 저자 관점 JSONB 및 prompt_version 버전 관리 스키마 생성 (`lens/migration`, `declared`)
- [`CL-PPR-SQL-004`](../paper/CL-PPR-SQL-004.md) — pgvector 버전 안전 갱신 가드, 저자(authors)·paper_authors·OpenAlex 병합 리다이렉트·증분 워터마크 테이블 추가 (`paper/migration`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-LNS-AOU-005`](CL-LNS-AOU-005.md) — 공유 DB 테이블 `lens_comparisons` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](CL-LNS-AOU-007.md) — 공유 DB 테이블 `author_trajectories` (`lens/adapter-out`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
