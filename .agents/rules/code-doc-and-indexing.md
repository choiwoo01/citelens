---
trigger: always_on
description: CiteLens 필수 코드 헤더(@citelens-*), 코드 문서 카드, 양방향 의존성 자동 인덱싱, 루트 WORK_DASHBOARD.md 관리 규칙
---

# CiteLens Code Documentation, Bidirectional Indexing & Human Oversight Rules

AI 에이전트는 추측이나 전역 grep 대신 **기계판독 코드 맵(`docs/code-map/`)**으로 코드를 찾고, 모든 변경의 영향 범위를 검증하며, 사용자가 프로젝트 루트에서 작업 과정을 즉시 파악할 수 있도록 **`WORK_DASHBOARD.md`**를 상시 최신화한다.

## 1. 컴포넌트 고유 ID 규격 (`CL-<FEAT>-<LAYER>-<NNN>`)

- **Feature 약어:** `SHR`(shared), `PPR`(paper), `FLT`(filterassist), `TRE`(dependencytree), `LNS`(lens), `ING`(ingestion), `JOB`(analysisjob)
- **Layer 약어:**
  - Backend: `DOM`, `PIN`, `POU`, `APP`, `AIN`, `AOU`, `CFG`
  - Frontend: `MDL`, `API`, `HOK`, `CMP`, `CFG`
  - SQL: `SQL`
- **예시:** `CL-TRE-DOM-001`, `CL-TRE-APP-001`, `CL-TRE-API-001`, `CL-PPR-SQL-001`

## 2. 모든 프로덕션 파일 상단 `@citelens-*` 헤더 의무화

- 대상: `backend/src/main/java/**/*.java`, `backend/src/main/resources/db/migration/**/*.sql`, `frontend/src/**/*.{ts,tsx}` (테스트·`.d.ts` 제외).
- Java/TS 필수 태그 8개: `@citelens-id`, `@citelens-feature`, `@citelens-layer`, `@citelens-pattern`, `@citelens-role`, `@citelens-reqs`, `@citelens-doc`, `@citelens-depends-on`
- SQL 필수 태그 7개: `@citelens-id`, `@citelens-feature`, `@citelens-layer`, `@citelens-role`, `@citelens-reqs`, `@citelens-doc`, `@citelens-db-tables`
- 선택 태그: `@citelens-db-tables`, `@citelens-endpoints` (Java↔TS 크로스스택 자동 링크 키), `@citelens-allow-large: ADR-NNN 사유`
- `@citelens-doc` 경로는 반드시 `docs/code-map/modules/<feature>/<ID>.md`와 정확히 일치해야 한다.
- **선언 의존성 일치:** 실제 코드 `import`로 참조하는 모든 타 컴포넌트 ID는 `@citelens-depends-on`에도 빠짐없이 기재한다(`UNDECLARED_DEPENDENCY` 차단).

## 3. 컴포넌트 코드 문서 카드 및 양방향 자동 인덱싱

1. **문서 카드 (`docs/code-map/modules/<feature>/<ID>.md`):**
   - `.agents/skills/agent-coding-workflow/resources/module-doc-template.md` 양식으로 YAML frontmatter(`file:` 포함)와 6개 섹션(책임·비책임, 공개 계약·불변식, 적용 OOP 패턴 근거, 연관 상호작용, 수정 주의사항, 변경 이력)을 유지한다.
   - 신규 Feature 개설 시 `docs/code-map/modules/<feature>/_FEATURE.md`를 함께 작성한다.
   - 소스 파일을 삭제·이동하면 고아 문서(`ORPHAN_CODE_DOC`)가 남지 않도록 함께 정리한다.
2. **작업 전 조회 (`query_index.py`):**
   - 코드를 수정하기 전 `--req`, `--feature`, `--impact <ID|파일>`로 직·간접 호출자(`used_by`), 크로스스택 링크, 연관 테스트를 확인하고 관련 문서 카드를 먼저 읽는다.
3. **작업 후 동기화 및 검증:**
   - `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync` 실행으로 `INDEX.json`, `INDEX.md`, `DEPENDENCY_GRAPH.md`, 모든 문서 카드의 `<!-- AUTO-INDEX:START/END -->` 양방향 링크, `WORK_DASHBOARD.md` 메트릭을 갱신한다.
   - `python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict`로 규칙 위반·문서 누락·드리프트 **0건**을 확인한다.

## 4. 루트 인간 확인 문서 (`WORK_DASHBOARD.md`) 상시 관리

- 파일 변경 또는 테스트·벤치마크 실행이 있는 **모든 턴** 종료 전에 루트 폴더의 `WORK_DASHBOARD.md`를 갱신한다.
- 타임라인 최상단 항목에는 반드시 다음을 사람이 읽기 쉬운 한국어로 기록한다:
  1. 무엇을 왜 했는가 (`FR-xxx`/`NFR-xx`)
  2. 적용한 OOP 패턴·설계 선택과 이유
  3. 변경 파일 및 코드 문서 링크
  4. 연관 모듈 영향 범위(Blast Radius)
  5. 실행한 검증·테스트 결과
  6. 사용자가 확인할 포인트와 다음 작업
