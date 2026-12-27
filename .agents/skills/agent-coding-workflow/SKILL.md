---
name: agent-coding-workflow
description: CiteLens 저장소에서 프로덕션 코드(Java 21/Spring Boot, React 18/TypeScript, SQL 마이그레이션)를 작성·수정·리팩토링·리뷰·인덱싱할 때 반드시 따른다. 기계식 코드 맵 조회, Agent-First OOP 설계 게이트, 필수 헤더·문서 카드 작성, 양방향 인덱싱 동기화, 정적 검증, 루트 대시보드 및 개발 일지 갱신 절차를 제공한다.
---

# CiteLens Agent-First Coding Workflow

이 스킬은 CiteLens의 모든 프로덕션 코드 작업에서 **기계적 탐색 → 강한 응집·약한 결합 OOP 구현 → 양방향 문서·인덱싱 → 정적 검증 → 인간 확인 대시보드/개발 일지 갱신**을 일관되게 강제하기 위한 표준 실행 절차다.

## 1단계: 수정 전 기계식 인덱스 조회 및 영향 범위 파악 (필수)

grep 탐색이나 무작위 파일 열기 대신 `query_index.py`를 1회 호출해 관련 모듈과 폭발 반경(Blast Radius)을 먼저 파악한다.

```bash
# 요구사항 기준 컴포넌트 조회
python3 .agents/skills/agent-coding-workflow/scripts/query_index.py --req FR-301

# Feature(Bounded Context) 전체 구조 조회
python3 .agents/skills/agent-coding-workflow/scripts/query_index.py --feature dependencytree

# 수정 대상 컴포넌트 또는 파일의 전이 영향 범위(역참조 + 크로스스택 + 연관 테스트) 조회
python3 .agents/skills/agent-coding-workflow/scripts/query_index.py --impact CL-TRE-DOM-001
```

- 조회 결과에 표시된 `Root doc` 및 `depth 1` 영향 문서 카드(`docs/code-map/modules/<feature>/<ID>.md`)를 먼저 읽고 **책임 경계·불변식·수정 주의사항**을 확인한 뒤 코드를 설계한다.

## 2단계: Agent-First OOP & Hexagonal 설계 게이트

코드 작성 전에 [oop-patterns-catalog.md](./references/oop-patterns-catalog.md)와 `.agents/rules/agent-oop-architecture.md`를 기준으로 아래 항목을 확인한다.

- **Feature 소속 결정:** `shared`, `paper`, `filterassist`, `dependencytree`, `lens`, `ingestion`, `analysisjob` 중 정확히 하나.
- **Layer 배치 결정:**
  - Backend: `domain`, `port-in`, `port-out`, `application`, `adapter-in`, `adapter-out`, `config`
  - Frontend: `model`, `api`, `hooks`, `components`, `config`
  - SQL: `migration`
- **패턴 점검:**
  - `domain/`은 순수 Java 21만 사용(Spring/JPA/Jackson/Resilience4j/SQL import 금지).
  - Application Service는 **1 UseCase = 1 Handler Class**(공개 메서드 1개).
  - 값 객체는 `record` + 컴팩트 생성자 불변식 검증, 상태·결과 타입은 `sealed interface`.
  - 상속 대신 합성 + `interface` Strategy/Policy/Pipeline-Step 사용.
  - `@Data`, `@Setter`, 필드 `@Autowired`, `BeanUtils.copyProperties`, TS `any` 금지.

## 3단계: `@citelens-*` 기계판독 헤더와 함께 구현

모든 프로덕션 파일 상단에 필수 헤더 블록을 배치한다(`PreToolUse` 훅이 저장 직전에 검증하고 위반 시 `deny` 차단한다).

- Java 헤더 템플릿: [java-file-header.txt](./resources/java-file-header.txt)
- TypeScript/TSX 헤더 템플릿: [ts-file-header.txt](./resources/ts-file-header.txt)
- SQL 마이그레이션 헤더 예시:
  ```sql
  -- @citelens-id: CL-PPR-SQL-001
  -- @citelens-feature: paper
  -- @citelens-layer: migration
  -- @citelens-role: papers 및 paper_external_ids 초기 스키마와 인덱스 생성
  -- @citelens-reqs: FR-101, FR-102, NFR-01
  -- @citelens-doc: docs/code-map/modules/paper/CL-PPR-SQL-001.md
  -- @citelens-db-tables: papers, paper_external_ids
  ```
- 크기 상한: Java **250줄**, TS/TSX **220줄** 초과 금지(예외는 반드시 `@citelens-allow-large: ADR-NNN 사유`).

## 4단계: 코드 문서 카드 작성·갱신 및 양방향 인덱싱 동기화

1. 신규 프로덕션 파일마다 `docs/code-map/modules/<feature>/<ID>.md`를 [module-doc-template.md](./resources/module-doc-template.md) 양식으로 생성한다.
2. 신규 Feature를 처음 개설할 때 `docs/code-map/modules/<feature>/_FEATURE.md`를 [feature-doc-template.md](./resources/feature-doc-template.md) 양식으로 생성한다.
3. 기존 파일의 계약·불변식·의존성이 바뀌었다면 해당 코드 문서 카드의 본문과 변경 이력을 함께 갱신한다.
4. 자동 인덱싱을 실행해 **`INDEX.json`, `INDEX.md`, `DEPENDENCY_GRAPH.md`, 모든 문서 카드의 `AUTO-INDEX` 양방향 링크, `WORK_DASHBOARD.md` 메트릭**을 동기화한다.

```bash
python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync
```

## 5단계: 정적 규칙 · 드리프트 · 테스트 검증

```bash
python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict
python3 .agents/skills/adversarial-audit/scripts/audit_tracker.py check --validate-ledger
```

- 백엔드/프론트엔드 코드가 추가된 이후에는 해당 테스트(`./gradlew test`, `ArchUnit`, `npm test` 등)를 함께 실행한다.
- 실패 항목(`UNDECLARED_DEPENDENCY`, `MISSING_CODE_DOC`, `STALE_INDEX`, OOP/계층 위반 등)을 **0건**으로 해결한 뒤 다음 단계로 넘어간다.
- `audit_tracker.py check --validate-ledger`가 **`[AUDIT DUE]`**를 보고하거나 주요 단계 전환·마일스톤 커밋 직전에는 반드시 [`.agents/skills/adversarial-audit/SKILL.md`](../adversarial-audit/SKILL.md)의 **전면 불신(Assume-Broken) 적대적 차분 감사**와 [`.agents/rules/zero-trust-stage-audit.md`](../../rules/zero-trust-stage-audit.md)의 **9대 Zero-Trust Stage-Gate Audit**(`clean bootJar test`, 실DB/Redis/HTTP 검증, OpenAPI 일치, 시크릿/H2 스캔, ADR-코드 일치, 장애·폴백 실실행, Git 위생)을 독립 수행하고 `docs/audits/AUDIT_LEDGER.json`을 갱신한다.

## 6단계: 인간 확인 대시보드(`WORK_DASHBOARD.md`) 및 개발 일지(`log-session`) 갱신

1. 프로젝트 루트의 `WORK_DASHBOARD.md`를 열어:
   - 요구사항 진행 현황판(해당 `FR`/`NFR` 상태, 구현 Component ID, 검증 링크)을 최신화하고,
   - **에이전트 작업 과정 타임라인** 최상단에 *"무엇을 왜 했는가 / 적용 OOP 패턴과 이유 / 변경 파일·문서 링크 / 연관 모듈 영향 범위 / 검증 결과 / 사용자 확인 포인트 및 다음 작업"*을 간결한 한국어로 추가한다.
2. `.agents/skills/log-session/SKILL.md` 절차에 따라 현재 세션의 `docs/devlog/YYYY-MM-DD-NN-주제.md`(및 해당 시 `docs/adr/`, `docs/benchmarks/`)를 생성·누적 갱신한다.
