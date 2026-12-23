# [2026-12-23-01] AI-Agent-First 코딩 거버넌스 · 양방향 코드 인덱싱 · 루트 대시보드 · 4중 강제 체계 구축

- **작성일:** 2026-12-23
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 버전 / 마일스톤:** Phase 0 (아키텍처·코딩 거버넌스 기반 구축)
- **관련 요구사항:** `NFR-06` (관측성 및 진화 추적), 전 기능(`FR-101`~`FR-502`) 구현 표준
- **관련 ADR / 벤치마크:** [`docs/adr/001~006`](../adr/), [`docs/benchmarks/EXPERIMENTS_MATRIX.md`](../benchmarks/EXPERIMENTS_MATRIX.md)

---

## 1. 작업 목표
- CiteLens의 실제 코딩을 전적으로 AI 에이전트가 수행할 계획이므로, 인간 개발자의 관행(거대 파일 통합, 가변 DTO, 전역 grep 탐색, 사후 문서화)이 아닌 **AI 에이전트에 최적화된 OOP·강응집·약결합 코딩 규칙**을 수립한다.
- 모든 코드에 **필수 코드 문서와 양방향 의존성 자동 인덱싱**을 결합해 에이전트가 연관 관계와 수정 영향 범위(Blast Radius)를 기계적으로 파악하도록 하고, 사용자가 루트 폴더에서 작업 과정을 한눈에 검수할 수 있는 **`WORK_DASHBOARD.md`**를 구축하며, **규칙 이탈을 물리적으로 차단하는 4중 강제 체계**를 완성한다.

## 2. 채팅 Q&A 및 의사결정 로그
1. **[Human-First vs Agent-First OOP 설계 전환]**
   - **사용자 요구/의도:** 코딩을 AI 에이전트가 전담하므로 파일 수·보일러플레이트 부담을 감수하더라도 강한 응집력, 낮은 결합도, 철저한 OOP와 코드 문서 기반의 기계적 탐색성을 최우선으로 강제하고 싶음.
   - **검토 대안:**
     - *대안 A (텍스트 규칙만 `GEMINI.md`에 추가):* 컨텍스트가 길어지거나 모델이 급하게 코드를 작성할 때 규칙 누락·Drift 발생 가능성이 높음.
     - *대안 B (채택 — 4중 강제 체계):* Always-On 규칙(`GEMINI.md`, `.agents/rules/*.md`) + 워크플로우 스킬(`agent-coding-workflow`) + Antigravity 라이프사이클 훅(`SessionStart`, `PreToolUse` 실시간 차단, `Stop` 통합 게이트) + Git `pre-commit` 훅(`.githooks/pre-commit`)으로 다중 봉인함.
   - **최종 결정 및 판단 근거:** 사용자 승인 후 즉시 구현. `v1.0` 코드 착수 시에는 `ArchUnit` 테스트(`ArchitectureFitnessTest.java`)로 Gradle 빌드·CI 계층까지 이중 봉인하도록 블루프린트를 카탈로그에 수록함.
2. **[양방향 코드 인덱싱 및 크로스스택 추적 구조]**
   - **검토 내용:** 단순 정방향 문서 목록만 있으면 핵심 도메인 모듈 수정 시 어떤 호출자·API·테스트가 깨지는지 찾기 어렵고, 백엔드(Java)와 프론트엔드(TS)·DB(SQL) 사이의 연결이 끊어지기 쉬움.
   - **최종 결정:** `@citelens-*` 기계판독 헤더 + `docs/code-map/modules/<feature>/<ID>.md` 카드 + `index_codebase.py`(AST/정규식 기반 실제 `import` 해석, 역참조 `used_by` 자동 주입, REST 경로 `{paperId}`↔`${paperId}` 정규화 매칭 및 DB 테이블 공유 크로스스택 자동 링크, 테스트 파일 자동 매칭) + `query_index.py --impact` CLI로 완성함.
3. **[사용자 확인용 루트 대시보드 및 기존 `log-session` 통합]**
   - **최종 결정:** 루트에 `WORK_DASHBOARD.md`를 생성하고 `index_codebase.py --sync`가 메트릭 블록을 자동 갱신하며, 기존 `stop_hook.py`를 확장해 `docs/chat-raw/` 마스킹 자동 백업은 그대로 유지하면서 **코드 규칙·인덱스 드리프트·`WORK_DASHBOARD.md`·`docs/devlog/`**를 단일 `Stop` 게이트(턴당 최대 2회 보정, 무한 루프 차단)에서 검사하도록 통합함.
4. **[2차 보강 — 인턴십 대용 포트폴리오 정량 증명 거버넌스 및 ADR·실험 매트릭스 확정]**
   - **가설 / 사용자 의도:** 기존 졸업작품(`Capstone_AI_MoodSnapper` — 실시간 WebSocket·파일 전송·Signed URL·스트리밍 ZIP)과 대비되는 **복합 검색·그래프 탐색·LLM 비용/장애 제어·재현 가능한 쿼리/적재 튜닝** 역량을 개발 착수 전부터 규칙과 산출물 템플릿으로 고정해야 구현 중 측정 왜곡과 근거 누락을 막을 수 있음.
   - **관측 / 기존 대비 Gap:** `docs/프로젝트기획.md` `v0.2`에는 큰 골격이 있었으나, ① Docker Compose `profiles`/JVM `-Xmx` 상한, ② H2 금지 + `Testcontainers` 강제, ③ `OpenTelemetry` Span 계측, ④ PostgreSQL 네이티브 `CYCLE` 절·`pg_trgm` GIN·역방향 커버링 인덱스, ⑤ 화이트리스트 Filter AST·`statement_timeout`·스탬피드 방어, ⑥ `prompt_version` 및 JDBC Batch/`COPY`, ⑦ `docs/adr/001~006` 실문서와 `EXP-01~06` 매트릭스가 비어 있었음.
   - **최종 결정:** 로컬 호스트 메모리 실측(`RAM 15 GiB / Swap 4.0 GiB`)에도 불구하고 재현성·Cloud Run 동등성을 위해 컨테이너별 `cpus`/`memory`/`-Xmx` 제한과 `profiles` 분리를 규칙화하고, SRS `v0.3`, `ADR-001~006`, `EXPERIMENTS_MATRIX.md`, 템플릿·패턴 카탈로그 고도화를 일괄 반영함.
5. **[3차 구현 — `Phase 0` 잔여 A 그룹 산출물(환경·Flyway DDL·OpenAPI·기준 데이터) 동결]**
   - **가설 / 설계 선택:** 단일 거대 `V1__init.sql` 대신 4개 Bounded Context(`paper`, `dependencytree`, `lens`, `analysisjob`)별 `V1~V4` 마이그레이션으로 나누면, `@citelens-depends-on`과 코드 문서 카드를 통해 `papers` 스키마 변경의 폭발 반경(`CL-TRE/LNS/JOB-SQL-001`)을 기계적으로 추적할 수 있음.
   - **환경 관측:** 현재 로컬 셸에서 `docker` 바이너리가 미설치(또는 PATH 미노출) 상태로 확인됨. 따라서 `docker-compose.yml`은 문법·구조 검증(`pyyaml`)을 수행하고 실제 컨테이너 기동/`Testcontainers`는 Docker 연동 후 검증 예정으로 명시함.
   - **최종 결정:** `README.md`, `.env.example`, `docker-compose.yml`(4개 `profiles`: `app`/`grobid`/`loadtest`/`observability`), `prometheus.yml`, Flyway `V1~V4` + 문서 카드 8개, `docs/api/openapi.yaml`, `venue-dictionary.json`, `filter-assist-v1.0.json`, `lens-v1.0.json`을 동결 완료함.
6. **[4차 보강 — Google AI Pro 최대 활용을 위한 Gemini 기본 LLM 전환 및 API 키 가이드 작성]**
   - **사용자 의도 / 가설:** Google AI Pro 구독자이므로 별도 OpenAI 과금 대신 Gemini 생태계 혜택(월 \$10 Google Cloud/Gemini API 크레딧, 12개월 누적 이월)을 극대화하면 `v1.0`~`v2.0` 실전 테스트·대량 분석 비용을 사실상 \$0 추가 과금 이내로 통제할 수 있음.
   - **최종 결정:** `.env.example` 기본 공급자를 `gemini`로 전환하고, 사용자 Paid Tier 1 할당량(`flash-lite` `4K RPM / 4M TPM / 150K RPD`, `helium` `1K RPM / 2M TPM / 10K RPD`) 및 2027-01-01 `3.8-flash`/`3.6-flash` 단가 동일화(`$1.50 / $7.50`)를 근거로 **`GEMINI_FILTER_MODEL=gemini-3.5-flash-lite` (`thinking_level=minimal`) + `GEMINI_LENS_MODEL=gemini-helium` (`thinking_level=low`)**, `GEMINI_USE_BATCH_API`, 월 예산 소프트/하드캡(`$8.00`/`$9.50`)을 최종 확정함. `S2_API_KEY` 승인 대기 중에는 `OpenAlex`+`arXiv`만으로 `v1.0`을 진행하고 [docs/API_KEYS_GUIDE.md](../API_KEYS_GUIDE.md)에 발급 절차·`x-goog-api-key` `curl` 확인·`EXP-05` 모델 A/B 비교 전략·보안 체크리스트를 정리함.

## 3. 구현 및 변경 내역
- **Always-On 규칙:**
  - `GEMINI.md`: Agent-First OOP, 코드 문서화/인덱싱, 루트 대시보드, 4중 물리 강제 규칙 추가
  - `.agents/rules/agent-oop-architecture.md`: 7개 Bounded Context, 헥사고날 계층 방향, 허용/금지 OOP 패턴, Java 250줄 / TS 220줄 상한 규칙
  - `.agents/rules/code-doc-and-indexing.md`: `CL-<FEAT>-<LAYER>-<NNN>` ID 규격, `@citelens-*` 헤더, 코드 문서 카드, 양방향 자동 인덱싱, `WORK_DASHBOARD.md` 관리 규칙
- **스킬 및 자동화 스크립트 (`.agents/skills/agent-coding-workflow/`):**
  - `SKILL.md`: 6단계 표준 에이전트 코딩 워크플로우
  - `scripts/validate_code_rules.py`: 정적 OOP·계층·크기·헤더·문서·의존성 선언·인덱스 드리프트 통합 검증기 (Single Source of Truth)
  - `scripts/index_codebase.py`: `INDEX.json`, `INDEX.md`, `DEPENDENCY_GRAPH.md`, 문서 카드 `AUTO-INDEX`, `WORK_DASHBOARD.md` 메트릭 동기화/검증
  - `scripts/query_index.py`: `--id`, `--req`, `--feature`, `--impact`, `--check-drift` 기계식 조회 CLI
  - `scripts/pre_write_guard.py`: `PreToolUse` (`write_file|edit_file`) 실시간 위반 차단 훅(`edit_file` 메모리 시뮬레이션 포함)
  - `scripts/session_start_hook.py`: `SessionStart` 거버넌스 컨텍스트 주입 훅
  - `resources/{module-doc-template.md,feature-doc-template.md,java-file-header.txt,ts-file-header.txt}`
  - `references/oop-patterns-catalog.md`: `FR-101`~`FR-502`별 OOP 패턴 매핑 및 `ArchUnit` 블루프린트
- **라이프사이클 훅 · Git 훅 · 기존 스킬 연동:**
  - `.agents/hooks.json`: `SessionStart`, `PreToolUse`, `Stop` 3종 훅 등록
  - `.agents/skills/log-session/scripts/stop_hook.py`: 원문 자동 백업 유지 + 코드 규칙/인덱스/`WORK_DASHBOARD.md`/`docs/devlog/` 통합 게이트로 고도화
  - `.agents/skills/log-session/SKILL.md`: 마감 단계 `WORK_DASHBOARD.md` 동기화 지침 추가
  - `.githooks/pre-commit` (`git config core.hooksPath .githooks` 활성화)
- **코드 맵 및 루트 대시보드:**
  - `WORK_DASHBOARD.md`, `docs/code-map/README.md`, `docs/code-map/INDEX.json`, `docs/code-map/INDEX.md`, `docs/code-map/DEPENDENCY_GRAPH.md`, `docs/code-map/modules/.gitkeep`
- **정리:** `.agents/rules/.gitkeep`, `docs/adr/.gitkeep`, `docs/benchmarks/.gitkeep` 삭제
- **2차 포트폴리오 증명 보강 추가·수정 파일:**
  - `.agents/rules/portfolio-evidence-and-perf.md`: 실측 신뢰도(`profiles`/`-Xmx`/`Testcontainers`/`OpenTelemetry`), 3대 난제 가드레일, `EXP-01~06`, 가설 중심 로그 상시 규칙 신설
  - `GEMINI.md`: 섹션 6(포트폴리오 정량 증명·실측 신뢰도 규칙) 추가
  - `docs/프로젝트기획.md`: `v0.2` → `v0.3` (Filter AST, `statement_timeout`, 정규화 해시 캐시, `pg_trgm`, `CYCLE` 절, `(cited_paper_id, citing_paper_id)`, `prompt_version`, JDBC Batch/`COPY`, `OpenTelemetry`/`Testcontainers`, `ADR-006`, `EXP-01~06` 매핑)
  - `docs/adr/001~006-*.md`: 초기 핵심 아키텍처 의사결정 기록 6종 신규 작성
  - `docs/benchmarks/EXPERIMENTS_MATRIX.md`: `EXP-01~06` Before → After 표준 실험 매트릭스 및 `benchmarks/` 재현 패키지 규약 신설
  - `.agents/skills/log-session/resources/{benchmark-template.md,devlog-template.md}`: 컨테이너/JVM 스펙 표·`EXPLAIN (ANALYZE, BUFFERS)` 발췌·가설 기반 인과 로그 구조 강화
  - `.agents/skills/agent-coding-workflow/references/oop-patterns-catalog.md`: `FilterAstNode`, `DryRunCountStrategy`, `KeysetCursor`, `PromptVersion`, `BulkPaperUpsertPort` 추가
  - `WORK_DASHBOARD.md`: 포트폴리오 포지셔닝, `EXP-01~06` 현황판, `ADR-001~006` 현황판 및 2차 타임라인 추가
- **3차 `Phase 0` A 그룹 마감 추가 파일:**
  - 루트·인프라: `README.md`, `.env.example`, `docker-compose.yml`, `infra/observability/prometheus.yml`
  - Flyway 물리 DDL (최초 등록 프로덕션 파일 4개): `V1__init_extensions_and_papers.sql` (`CL-PPR-SQL-001`), `V2__init_citation_edges.sql` (`CL-TRE-SQL-001`), `V3__init_paper_lenses.sql` (`CL-LNS-SQL-001`), `V4__init_analysis_jobs_and_outbox.sql` (`CL-JOB-SQL-001`)
  - 코드 문서 카드·Feature 문서 (8개): `docs/code-map/modules/{paper,dependencytree,lens,analysisjob}/{_FEATURE.md,CL-*-SQL-001.md}` (`docs/code-map/modules/.gitkeep` 삭제)
  - API·도메인 기준 데이터: `docs/api/openapi.yaml`, `backend/src/main/resources/data/venue-dictionary.json`, `backend/src/main/resources/prompts/{filter-assist-v1.0.json,lens-v1.0.json}`
- **4차 Google Gemini 전환 & API 키 가이드:**
  - `docs/API_KEYS_GUIDE.md`: 전체 필수 API 키 발급 절차, Google AI Pro 월 \$10 크레딧 연동, 2티어 운용 및 4대 비용 절감 전략, `curl` 검증 예시, 보안 체크리스트
  - `.env.example`, `docs/프로젝트기획.md`, `README.md`, `WORK_DASHBOARD.md`: Gemini 기본 공급자 전환 및 가이드 링크 반영

### 핵심 로직 / 검증 규약 메모
- 모든 Python 스크립트는 외부 패키지 없이 표준 라이브러리만 사용하여 실행 환경 의존성 제거.
- Antigravity `hooks.json`의 엄격한 camelCase protojson 규약(`decision`/`reason`, `injectSteps`)과 실행 `cwd = .agents/`를 준수함.
- `index_codebase.py --check`는 `INDEX.json`의 `generated_at` 타임스탬프를 제외한 시맨틱 본문을 비교하여 불필요한 git diff churn과 거짓 드리프트 오류를 차단함.

## 4. 검증 및 수치 (테스트 기록)
- **실행 환경 / 명령어:**
  ```bash
  # 1) 초기 코드 맵 및 대시보드 메트릭 생성
  python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync

  # 2) 격리 Fixture(Java + TS + SQL + Test) 기반 31개 자동화 어설션 검증
  python3 /tmp/test_citelens_governance.py

  # 3) 라이브 워크스페이스 검증 및 Git pre-commit 훅 검증
  python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict
  python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --check
  .githooks/pre-commit
  ```
- **단위·통합 검증 결과:**
  - 격리 검증 스위트 **31/31 통과 (`ALL 31 GOVERNANCE ASSERTIONS PASSED!`)**:
    - `PreToolUse` (`pre_write_guard.py`): **17/17 통과** (헤더 누락, `domain` Spring/JPA `write_file`·`edit_file` 차단, `@Data`/`@Setter`/`@Autowired`/`BeanUtils.copyProperties`/`extends BaseClass`, 예외 상속 허용, 251줄 초과 차단 및 ADR 예외 허용, 다중 공개 메서드 Service 차단, 타 Feature `adapter` import 차단, TS `: any`, `components/` 직접 `fetch`, 테스트·문서 예외 허용)
    - `index_codebase.py` / `query_index.py` / `validate_code_rules.py`: **8/8 통과** (양방향 `used_by` 링크, Java `{paperId}`↔TS `${paperId}` 크로스스택 링크, DB 테이블 링크, 전이 영향 범위 및 테스트 탐색, `--req`/`--feature`/`--id`, `--strict`, `UNDECLARED_DEPENDENCY`, `STALE_INDEX` 검출)
    - `SessionStart` / `Stop` 훅 (`cwd=.agents`): **6/6 통과** (protojson 계약, `WORK_DASHBOARD.md`/`docs/devlog/` 누락 차단, `STALE_INDEX` 차단, 전체 충족 시 정상 종료, `executionNum == 2` 루프 가드, 읽기 전용 Q&A 종료 및 `docs/chat-raw/` 백업)
  - 라이브 워크스페이스: `validate_code_rules.py --strict`, `index_codebase.py --check`, `.githooks/pre-commit` **전 항목 exit 0 통과** (`프로덕션 파일 0개, 등록 컴포넌트 0개`).
- **에러 재현 및 트러블슈팅 로그:**
  - `index_codebase.py` 내 `NFR-03` 설명 문자열의 `\$` 이스케이프를 raw string(`r"..."`)으로 교정해 Python 3.12 `SyntaxWarning` 발생 가능성을 사전 제거함.
- **정량 지표 (Before → After):**
  | 측정 항목 | 목표 (SLO) | 개선 전 (Before) | 개선 후 (After) | 비고 |
  | --- | --- | --- | --- | --- |
  | 코딩 규칙 강제 계층 | 다중 물리 차단 | 텍스트 규칙 일부(`GEMINI.md`) | **4중 강제** (규칙·스킬·3종 훅·Git 훅) | 31/31 어설션 통과 |
  | 코드 탐색·영향 범위 조회 | 기계식 1회 조회 | 수동 grep | `query_index.py` + `INDEX.json` | 양방향·크로스스택 링크 자동 생성 |
  | 루트 작업 검수 대시보드 | 단일 진입점 | 부재 | `WORK_DASHBOARD.md` (메트릭 자동 갱신) | `Stop` 훅으로 매 턴 갱신 강제 |

## 5. 다음 작업 (Next Step)
- [ ] Docker Engine/WSL2 Docker 연동 확인 후 `docker compose --profile app up -d` 및 Flyway 마이그레이션 실DB 구동 검증
- [ ] `v1.0` 구현 착수 (B 그룹): `backend/`(`Testcontainers` + `ArchUnit` + `OpenTelemetry` + Dockerfile), `frontend/`(Vite + React 18 + TS strict + React Flow + Dagre), `benchmarks/{seed,k6,sql}/`, 골든 샘플 20편 검수표, `.github/workflows/ci.yml`
