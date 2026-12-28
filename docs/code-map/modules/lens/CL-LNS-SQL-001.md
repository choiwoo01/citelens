---
id: CL-LNS-SQL-001
feature: lens
layer: migration
file: backend/src/main/resources/db/migration/V3__init_paper_lenses.sql
reqs: [FR-401, FR-402, NFR-04, NFR-07]
pattern: SQL Migration
---

# CL-LNS-SQL-001 — `paper_lenses` 5축 저자 관점 및 `prompt_version` 스키마

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 구조화 5축 저자 관점(`axes_payload JSONB`), 검증 통과 축 수, `source_mode`, `schema_version`, `prompt_version`, `model_name`, 토큰 사용량 및 강등 업그레이드 플래그(`upgrade_pending`) 영속 스키마 정의.
- **비책임 (Does NOT Own):** 원문 PDF 및 TEI XML 영구 저장(`NFR-07` 저작권 원칙상 파기).

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `source_mode`: `FULL_TEXT_VERIFIED | ABSTRACT_ONLY`
- `UNIQUE (paper_id, source_mode, schema_version, prompt_version)` — 동일 버전 결과 중복 저장 방지 및 프롬프트 A/B 품질 비교 지원
- `verified_axis_count`: `0..6` (`v2.0` `AUTHOR_TRAJECTORY` 확장 수용)

## 3. 적용 OOP/데이터 설계 패턴 및 선택 근거
- `schema_version` + `prompt_version` + `model_name` 동시 기록으로 프롬프트 개선 전후 품질·토큰 단가 회귀 비교를 가능하게 한다(`ADR-003`, `EXP-05`).
- `upgrade_pending = TRUE` 부분 인덱스로 GROBID 장애 시 `ABSTRACT_ONLY`로 강등된 논문의 후속 업그레이드 대상을 빠르게 스캔한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-SQL-001`(`papers.id`)을 참조한다. 비동기 생성 파이프라인은 `CL-JOB-SQL-001`과 연동된다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `axes_payload` JSON 스키마 변경 시 `backend/src/main/resources/prompts/lens-v1.0.json` 및 `schema_version` 증가 정책을 함께 확인한다.
- 단문 근거 스니펫(항목당 1~2문장) 저장 원칙(`NFR-07`)을 위반해 전체 본문을 적재하지 않는다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: Phase 0 물리 DDL 기준선 최초 작성 (`FR-401`, `FR-402`, `NFR-04`, `NFR-07`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-LNS-SQL-001`
- **소스 파일:** [`backend/src/main/resources/db/migration/V3__init_paper_lenses.sql`](../../../../backend/src/main/resources/db/migration/V3__init_paper_lenses.sql) (`35줄`, `sql`)
- **Bounded Context / Layer:** `lens` / `migration`
- **요구사항:** `FR-401`, `FR-402`, `NFR-04`, `NFR-07`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — pg_trgm 확장 및 papers, paper_external_ids 초기 스키마와 검색·필터 인덱스 생성 (`paper/migration`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-LNS-SQL-002`](CL-LNS-SQL-002.md) — 다중 논문 Diff Lens(lens_comparisons) 및 저자 관점 진화 궤적(author_trajectories) 테이블 생성 (`lens/migration`)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-LNS-AOU-001`](CL-LNS-AOU-001.md) — 공유 DB 테이블 `paper_lenses` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](CL-LNS-AOU-005.md) — 공유 DB 테이블 `paper_lenses` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](CL-LNS-AOU-007.md) — 공유 DB 테이블 `paper_lenses` (`lens/adapter-out`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
