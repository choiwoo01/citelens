---
id: CL-JOB-AOU-001
feature: analysisjob
layer: adapter-out
file: backend/src/main/java/com/citelens/analysisjob/adapter/out/persistence/JdbcAnalysisJobOutboxAdapter.java
reqs: [FR-502, NFR-03, NFR-05]
pattern: JdbcRepositoryAdapter
---

# CL-JOB-AOU-001 — JdbcAnalysisJobOutboxAdapter

## 1. 책임과 비책임 경계
- **책임:** `analysis_jobs`·`outbox_events` 원자 등록(`ON CONFLICT DO NOTHING`), 만료 Lease/재시도/고아 `PENDING`(60초 초과·활성 `READY` 이벤트 없음) 회수, `FOR UPDATE SKIP LOCKED` 소비, Fencing 갱신 SQL 실행.
- **비책임:** 외부 LLM/파서 호출.

## 2. 공개 계약 및 불변식
- `enqueueJobAndOutboxAtomic`은 `inserted == 1`일 때만 `outbox_events`를 삽입해 중복 발행을 차단한다.

## 3. 적용 OOP 패턴 및 선택 근거
- 명시적 JdbcClient SQL + 짧은 메서드 단위 `@Transactional`.

## 4. 연관 컴포넌트 상호작용
- `analysis_jobs`, `outbox_events`, `papers` 테이블 접근.

## 5. 수정 시 에이전트 주의사항
- `SKIP LOCKED`와 Fencing 조건(`locked_until > :now`)을 유지한다.

## 6. 변경 이력
- `2026-12-26`: `recoverExpiredLeases()`에 Outbox 선점 후 크래시 고아 `PENDING`(60초 임계 + `NOT EXISTS READY`) 회수 조건 추가 (`FR-502`, `NFR-05`)
- `2026-12-23`: 최초 작성 (`FR-502`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-JOB-AOU-001`
- **소스 파일:** [`backend/src/main/java/com/citelens/analysisjob/adapter/out/persistence/JdbcAnalysisJobOutboxAdapter.java`](../../../../backend/src/main/java/com/citelens/analysisjob/adapter/out/persistence/JdbcAnalysisJobOutboxAdapter.java) (`231줄`, `java`)
- **Bounded Context / Layer:** `analysisjob` / `adapter-out`
- **요구사항:** `FR-502`, `NFR-03`, `NFR-05`

### 정방향 의존 문서 (`depends_on`)
- [`CL-JOB-DOM-001`](CL-JOB-DOM-001.md) — 비동기 저자 관점 분석 작업 상태 열거형(DLQ 포함) (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-002`](CL-JOB-DOM-002.md) — 저자 관점 분석 대상 모드(FULL_TEXT, ABSTRACT_FALLBACK) 열거형 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-003`](CL-JOB-DOM-003.md) — Short-Lock/Lease 분석 작업 상태 머신 및 지수 백오프(10s→30s→90s)·DLQ 전이 모델 (`analysisjob/domain`, `code_import`)
- [`CL-JOB-DOM-004`](CL-JOB-DOM-004.md) — Transactional Outbox 이벤트 불변 record (`analysisjob/domain`, `code_import`)
- [`CL-JOB-POU-001`](CL-JOB-POU-001.md) — analysis_jobs 및 outbox_events 원자 등록·Lease·Fencing 영속 포트 (`analysisjob/port-out`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-FLT-AOU-002`](../filterassist/CL-FLT-AOU-002.md) — 공유 DB 테이블 `papers` (`filterassist/adapter-out`)
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-ING-AOU-019`](../ingestion/CL-ING-AOU-019.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-SQL-001`](CL-JOB-SQL-001.md) — 공유 DB 테이블 `analysis_jobs` (`analysisjob/migration`)
- [`CL-JOB-SQL-001`](CL-JOB-SQL-001.md) — 공유 DB 테이블 `outbox_events` (`analysisjob/migration`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `analysis_jobs` (`lens/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-005`](../lens/CL-LNS-AOU-005.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-LNS-AOU-007`](../lens/CL-LNS-AOU-007.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](../paper/CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](../paper/CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](../paper/CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-002`](../paper/CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](../paper/CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](../paper/CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-003`](../dependencytree/CL-TRE-AOU-003.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)
- [`CL-TRE-AOU-005`](../dependencytree/CL-TRE-AOU-005.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
