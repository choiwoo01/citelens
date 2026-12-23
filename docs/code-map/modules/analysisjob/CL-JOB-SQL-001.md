---
id: CL-JOB-SQL-001
feature: analysisjob
layer: migration
file: backend/src/main/resources/db/migration/V4__init_analysis_jobs_and_outbox.sql
reqs: [FR-502, NFR-03, NFR-05]
pattern: SQL Migration
---

# CL-JOB-SQL-001 — `analysis_jobs` · `outbox_events` 비동기 멱등 작업 스키마

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** 중복 LLM 분석 차단용 멱등 작업 테이블(`analysis_jobs`), Lease 만료 복구 부분 인덱스, Transactional Outbox 이벤트 테이블(`outbox_events`) 및 `READY` 폴링 부분 인덱스 정의.
- **비책임 (Does NOT Own):** 실제 GROBID/LLM 호출 실행 및 재시도 스케줄링 정책 구현.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- `analysis_jobs.status`: `PENDING | PROCESSING | DONE | PARTIAL | FAILED | DLQ`
- `UNIQUE (paper_id, target_mode, schema_version, prompt_version)` — 동시 100스레드 경합에서도 중복 작업 1건 보장(`NFR-03`)
- `outbox_events.status`: `READY | PUBLISHED | FAILED`

## 3. 적용 OOP/데이터 설계 패턴 및 선택 근거
- 장시간 외부 I/O 분산 락 안티패턴을 피하기 위해 `locked_until` DB Lease + `WHERE status = 'PROCESSING'` 부분 인덱스를 사용한다(`ADR-004`).
- `outbox_events` `WHERE status = 'READY'` 부분 인덱스로 `FOR UPDATE SKIP LOCKED` 폴링 비용을 활성 이벤트 크기에 비례하도록 묶는다(`ADR-003`).

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `CL-PPR-SQL-001`(`papers.id`)을 참조한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `locked_until` 갱신/완료 UPDATE 시에는 반드시 fencing 조건(`status = 'PROCESSING' AND locked_until > NOW()`)으로 지연 워커의 덮어쓰기를 방지한다.
- Flyway 마이그레이션 불변 원칙 준수(변경 시 신규 `V5+` 추가).

## 6. 변경 이력 (Change Log)
- `2026-12-23`: Phase 0 물리 DDL 기준선 최초 작성 (`FR-502`, `NFR-03`, `NFR-05`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-SQL-001`
- **소스 파일:** [`backend/src/main/resources/db/migration/V4__init_analysis_jobs_and_outbox.sql`](../../../../backend/src/main/resources/db/migration/V4__init_analysis_jobs_and_outbox.sql) (`55줄`, `sql`)
- **Bounded Context / Layer:** `analysisjob` / `migration`
- **요구사항:** `FR-502`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — pg_trgm 확장 및 papers, paper_external_ids 초기 스키마와 검색·필터 인덱스 생성 (`paper/migration`, `declared`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-JOB-AOU-001`](CL-JOB-AOU-001.md) — 공유 DB 테이블 `analysis_jobs` (`analysisjob/adapter-out`)
- [`CL-JOB-AOU-001`](CL-JOB-AOU-001.md) — 공유 DB 테이블 `outbox_events` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `analysis_jobs` (`lens/adapter-out`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
