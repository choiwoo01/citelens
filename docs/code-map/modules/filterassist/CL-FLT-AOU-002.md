---
id: CL-FLT-AOU-002
feature: filterassist
layer: adapter-out
file: backend/src/main/java/com/citelens/filterassist/adapter/out/persistence/JdbcFilterDryRunAdapter.java
reqs: [FR-202, NFR-01, NFR-04]
pattern: JdbcQueryAdapter
---

# CL-FLT-AOU-002 — JdbcFilterDryRunAdapter

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** `@Transactional(readOnly = true)` + `SET LOCAL statement_timeout` + `LIMIT 1001` 상한 CTE 기반 연도 분포/예상 건수/제외(프리프린트·철회) 건수/샘플 2편 조회.
- **비책임 (Does NOT Own):** Redis 캐시 및 자동 완화 루프는 소유하지 않는다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `executeDryRun(...)`
- **불변식 (Invariants):** `timeoutMs`는 `[50, 5000]` 범위 클램핑 후 리터럴 주입. 키워드는 바인딩 파라미터(`plainto_tsquery`)로만 조합해 부분 GIN 인덱스(`idx_papers_peer_reviewed_fts`)를 활용하고 `RETRACTED`는 항상 제외.
- **실패 / 예외 정책:** SQLState `57014`(타임아웃) 발생 시 `pg_class.reltuples` 근사치(`APPROXIMATE`) 반환.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** JdbcQueryAdapter (Explicit SQL)
- **선택 이유:** 정밀 `COUNT(*)` 풀 스캔을 제거하고 DB 보호 가드레일(`ADR-006`)을 명시적으로 통제한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- `papers` 테이블 및 `V5` 동료심사 Partial Index를 읽는다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- PostgreSQL `SET LOCAL statement_timeout`은 바인딩 `?`를 지원하지 않으므로 반드시 정수 클램핑을 유지한다.

## 6. 변경 이력 (Change Log)
- `2026-12-23`: 최초 작성 (`FR-202`, `NFR-01`, `NFR-04`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-AOU-002`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/adapter/out/persistence/JdbcFilterDryRunAdapter.java`](../../../../backend/src/main/java/com/citelens/filterassist/adapter/out/persistence/JdbcFilterDryRunAdapter.java) (`249줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `adapter-out`
- **요구사항:** `FR-202`, `NFR-01`, `NFR-04`

### 정방향 의존 문서 (`depends_on`)
- [`CL-FLT-DOM-002`](CL-FLT-DOM-002.md) — Dry-Run 예상 건수 산정 모드(EXACT, CAPPED, APPROXIMATE) 열거형 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-003`](CL-FLT-DOM-003.md) — 화이트리스트 기반 필터 프리셋 AST 정제·불변식 검증 값 객체 (`filterassist/domain`, `code_import`)
- [`CL-FLT-DOM-005`](CL-FLT-DOM-005.md) — 필터 추천 3종 프리셋 및 Dry-Run 미리보기 통합 도메인 결과 record (`filterassist/domain`, `code_import`)
- [`CL-FLT-POU-002`](CL-FLT-POU-002.md) — PostgreSQL statement_timeout 가드 기반 고속 Dry-Run 집계 포트 (`filterassist/port-out`, `code_import`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-007`](../paper/CL-PPR-DOM-007.md) — 논문 검색 정렬 기준 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-010`](../paper/CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-013`](../paper/CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-CFG-003`](../shared/CL-SHR-CFG-003.md) — Gemini, 프롬프트 버전, Dry-Run, 학술 API, GROBID, 비동기 작업 설정 불변 record (`shared/config`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- 없음 (진입점 또는 리프 컴포넌트)

### 크로스스택 / 공유 리소스 연관 문서
- [`CL-ING-AOU-001`](../ingestion/CL-ING-AOU-001.md) — 공유 DB 테이블 `papers` (`ingestion/adapter-out`)
- [`CL-JOB-AOU-001`](../analysisjob/CL-JOB-AOU-001.md) — 공유 DB 테이블 `papers` (`analysisjob/adapter-out`)
- [`CL-LNS-AOU-001`](../lens/CL-LNS-AOU-001.md) — 공유 DB 테이블 `papers` (`lens/adapter-out`)
- [`CL-PPR-AOU-001`](../paper/CL-PPR-AOU-001.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-003`](../paper/CL-PPR-AOU-003.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-AOU-004`](../paper/CL-PPR-AOU-004.md) — 공유 DB 테이블 `papers` (`paper/adapter-out`)
- [`CL-PPR-SQL-001`](../paper/CL-PPR-SQL-001.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-002`](../paper/CL-PPR-SQL-002.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-003`](../paper/CL-PPR-SQL-003.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-004`](../paper/CL-PPR-SQL-004.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-PPR-SQL-005`](../paper/CL-PPR-SQL-005.md) — 공유 DB 테이블 `papers` (`paper/migration`)
- [`CL-TRE-AOU-001`](../dependencytree/CL-TRE-AOU-001.md) — 공유 DB 테이블 `papers` (`dependencytree/adapter-out`)

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
