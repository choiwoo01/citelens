---
id: CL-FLT-AOU-004
feature: filterassist
layer: adapter-out
file: backend/src/main/java/com/citelens/filterassist/adapter/out/persistence/DryRunPaperRowMapper.java
reqs: [FR-202, NFR-01]
pattern: RowMapper
---

# CL-FLT-AOU-004 — DryRunPaperRowMapper

## 1. 책임과 비책임 경계 (Responsibilities & Non-Responsibilities)
- **책임 (Owns):** Dry-Run 샘플 논문 쿼리의 JDBC `ResultSet` 행을 `PaperSummaryView` 도메인 읽기 모델로 명시적 매핑한다.
- **비책임 (Does NOT Own):** SQL 조립, 트랜잭션 경계 제어, 타임아웃 폴백은 `JdbcFilterDryRunAdapter`가 소유한다.

## 2. 공개 계약 및 불변식 (Public Contract & Invariants)
- **주요 메서드 / 타입 / 엔드포인트:** `mapRow(ResultSet rs, int rowNum)` (`RowMapper<PaperSummaryView>`)
- **불변식 (Invariants):** nullable 컬럼(`published_date`, `cited_by_percentile`, SQL 배열 `topics`/`categories`)을 안전하게 변환하고, `paper.adapter.*` 내부 구현을 참조하지 않는다.
- **실패 / 예외 정책:** SQL 읽기 오류는 `SQLException`으로 호출부에 전파한다.

## 3. 적용 OOP 패턴 및 선택 근거 (Agent-First Design Rationale)
- **패턴:** RowMapper (Single Responsibility Extraction)
- **선택 이유:** `JdbcFilterDryRunAdapter`의 250줄 상한 초과를 방지하고 크로스 Feature 캡슐화를 지키면서 행 매핑 책임을 독립 모듈로 분리한다.

## 4. 연관 컴포넌트 상호작용 (Collaboration Notes)
- 같은 패키지(`filterassist.adapter.out.persistence`)의 `JdbcFilterDryRunAdapter`가 생성자 주입으로 사용한다.

## 5. 수정 시 에이전트 주의사항 (Agent Change Guardrails)
- `PaperSummaryView` 또는 `papers` 조회 SELECT 컬럼 변경 시 매핑 컬럼명을 1:1로 동기화한다.

## 6. 변경 이력 (Change Log)
- `2026-12-26`: `JdbcFilterDryRunAdapter`에서 행 매핑 분리 신설 (`FR-202`, `NFR-01`)

<!-- AUTO-INDEX:START -->
> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.

- **Component ID:** `CL-FLT-AOU-004`
- **소스 파일:** [`backend/src/main/java/com/citelens/filterassist/adapter/out/persistence/DryRunPaperRowMapper.java`](../../../../backend/src/main/java/com/citelens/filterassist/adapter/out/persistence/DryRunPaperRowMapper.java) (`63줄`, `java`)
- **Bounded Context / Layer:** `filterassist` / `adapter-out`
- **요구사항:** `FR-202`, `NFR-01`

### 정방향 의존 문서 (`depends_on`)
- [`CL-PPR-DOM-004`](../paper/CL-PPR-DOM-004.md) — 학회·저널 등급(TOP_CONF, TOP_JOURNAL, OTHER_VENUE, PREPRINT_ONLY) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-010`](../paper/CL-PPR-DOM-010.md) — 논문 검색 결과 요약 읽기 모델 불변 record (동료심사·FWCI·Topics 포함) (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-012`](../paper/CL-PPR-DOM-012.md) — 연구 분야 프로파일(CS_AI, BIOMED_HEALTH, GENERAL) 열거형 및 OpenAlex 매핑 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-013`](../paper/CL-PPR-DOM-013.md) — 학술 문서 유형(연구 논문, 메인 학회, 서베이, 워크숍, 프리프린트, 노이즈) 열거형 (`paper/domain`, `code_import`)
- [`CL-PPR-DOM-014`](../paper/CL-PPR-DOM-014.md) — 동료심사 및 사후 철회 신뢰성 등급 상태 열거형 (`paper/domain`, `code_import`)
- [`CL-SHR-DOM-001`](../shared/CL-SHR-DOM-001.md) — 정규화 논문 식별자(양수 long) 불변 값 객체 (`shared/domain`, `code_import`)

### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)
- [`CL-FLT-AOU-002`](CL-FLT-AOU-002.md) — statement_timeout·LIMIT 1001 상한 집계·부분 인덱스·제외 논문 건수 Dry-Run 어댑터 (`filterassist/adapter-out`)

### 크로스스택 / 공유 리소스 연관 문서
- 없음

### 연관 테스트 파일
- 자동 매칭된 테스트 파일 없음
<!-- AUTO-INDEX:END -->
