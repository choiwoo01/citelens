# CiteLens 프로젝트 작업 및 기록 규칙

## 1. 아키텍처 및 작업 통제
- 현재 개발 버전(`Phase 0` / `v1.0` / `v1.1` / `v1.2` / `v2.0`) 범위를 넘는 기술(`Kafka`, `Neo4j`, `Elasticsearch`, `Kubernetes` 등)을 임의로 추가하지 않는다. 인프라 확장은 반드시 `docs/프로젝트기획.md` 9장(ADR 전환 임계점)의 병목 수치가 증명된 이후에만 제안한다.
- 설계 변경이나 성능 개선을 제안할 때는 반드시 전후 검증 방법(`k6` 부하 테스트, PostgreSQL `EXPLAIN (ANALYZE, BUFFERS)`, `WireMock` 장애 주입, 단위·통합 테스트 코드)을 함께 제시한다.
- 복잡한 작업은 반드시 Planning 모드(`/plan`)로 `Implementation Plan`을 먼저 제시하고 승인 후 구현한다.
- **단계별 커밋·푸시 원칙:** 테스트·정적 검증(주요 전환 시 Zero-Trust 감사)을 통과한 논리적 작업 단위는 롤백과 안전 보관을 위해 항상 즉시 커밋하고 원격(`origin`)에 푸시한다(`.env`·시크릿·`backend/bin/`·`docs/chat-raw/` 제외 확인 필수).
- **주기적 전면 불신(Assume-Broken) 감사 원칙:** 변동이 있는 모든 코드·SQL·설정·계약·문서는 신뢰할 수 없고 틀리다는 가정으로 7대 적대적 공격 축에 따라 반증·실증하며, 주기적 감사 임계점(`audit_tracker.py`: 프로덕션 커밋 `3`개 / 파일 `6`개 / `250`줄 / 고위험 경로 `1`개) 도달 시 [`.agents/skills/adversarial-audit/SKILL.md`](.agents/skills/adversarial-audit/SKILL.md) 절차를 의무 수행한다.

## 2. Agent-First OOP · 강응집 · 약결합 코딩 규칙 (Always-On)
- 모든 코딩 작업은 인간 편의가 아닌 **AI 에이전트가 기계적으로 탐색·수정·검증하기 좋은 OOP 구조**로 수행한다.
- 상세 강제 규칙: [`.agents/rules/agent-oop-architecture.md`](.agents/rules/agent-oop-architecture.md) 및 워크플로우 스킬 [`.agents/skills/agent-coding-workflow/SKILL.md`](.agents/skills/agent-coding-workflow/SKILL.md).
- 핵심 요약:
  - 7개 Bounded Context(`shared`, `paper`, `filterassist`, `dependencytree`, `lens`, `ingestion`, `analysisjob`) 수직 슬라이스 + 헥사고날 아키텍처 강제.
  - `domain/` 순수 Java 21 전용, **1 UseCase = 1 Handler**, 불변 `record` / `sealed interface`, 합성·Strategy 우선, 생성자 주입 전용.
  - 금지: `@Data`, `@Setter`, 필드 `@Autowired`, `BeanUtils.copyProperties`, `domain`/`application` 상속(`extends`, 예외 제외), `domain`·`adapter-in` `@Transactional`, TS `any`, React `components/` 직접 `fetch`/`axios`, 타 Feature 내부(`adapter.*`/`application.service.*`) import.
  - 크기 상한: Java **250줄**, TS/TSX **220줄** (예외는 `@citelens-allow-large: ADR-NNN 사유`).

## 3. 필수 코드 문서화 · 양방향 인덱싱 · 루트 대시보드 (Always-On)
- 상세 규칙: [`.agents/rules/code-doc-and-indexing.md`](.agents/rules/code-doc-and-indexing.md).
- **탐색 선행:** 코드 수정 전 `python3 .agents/skills/agent-coding-workflow/scripts/query_index.py` (`--req`, `--feature`, `--impact`)로 영향 범위와 연관 문서 카드를 먼저 확인한다.
- **필수 헤더 및 문서 카드:** 모든 프로덕션 파일(Java/TS/SQL)에 `@citelens-*` 헤더와 `docs/code-map/modules/<feature>/<ID>.md` 코드 문서 카드를 1:1로 유지하고, 선언 의존성(`@citelens-depends-on`)과 실제 코드 `import`를 일치시킨다.
- **양방향 자동 인덱싱:** 코드·문서 변경 후 반드시 `index_codebase.py --sync` 및 `validate_code_rules.py --strict`를 실행하여 `docs/code-map/{INDEX.json,INDEX.md,DEPENDENCY_GRAPH.md}`, 문서 내 `AUTO-INDEX` 양방향 링크, `WORK_DASHBOARD.md` 메트릭을 100% 동기화한다.
- **사용자 확인용 루트 대시보드:** 작업·테스트가 포함된 모든 턴 종료 전에 프로젝트 루트의 [`WORK_DASHBOARD.md`](WORK_DASHBOARD.md)를 갱신해 사용자가 작업 과정·OOP 설계 의도·변경 영향 범위·검증 결과를 한눈에 이해할 수 있도록 관리한다.

## 4. 4중 물리 강제 메커니즘
1. **Always-On 규칙:** `GEMINI.md` + `.agents/rules/*.md` (OOP · 문서/인덱싱 · 엔지니어링 성능/검증 · **런타임 안전성·분산 상태·ADR 일치** [`.agents/rules/runtime-safety-and-resilience.md`](.agents/rules/runtime-safety-and-resilience.md) · **Zero-Trust 단계 감사** [`.agents/rules/zero-trust-stage-audit.md`](.agents/rules/zero-trust-stage-audit.md))
2. **표준 스킬:** `.agents/skills/agent-coding-workflow/SKILL.md` + `.agents/skills/adversarial-audit/SKILL.md` + `.agents/skills/log-session/SKILL.md`
3. **Antigravity 라이프사이클 훅 (`.agents/hooks.json`):** `SessionStart`(규칙·인덱스·**주기적 감사 상태** 주입), `PreToolUse`(`write_file`/`edit_file` 위반 즉시 `deny` 차단), `Stop`(원문 백업 + 코드 규칙/인덱스 드리프트/**주기적 적대적 감사 누락**/`WORK_DASHBOARD.md`/`docs/devlog/` 누락 시 자동 보완 강제)
4. **Git 훅 (`.githooks/pre-commit`):** 커밋 시 `validate_code_rules.py --strict`, `index_codebase.py --check`, `audit_tracker.py check --validate-ledger` 통과 필수

## 5. 엔지니어링 근거 및 테스트 자동 기록 규칙 (Always-On)
- **수동 호출 없이 상시 자동 기록:** 사용자가 `/log-session`을 직접 입력하지 않더라도, **코드·스키마·설정·문서 변경이나 테스트·벤치마크 실행이 포함된 작업을 완료할 때마다** 최종 응답 전에 `.agents/skills/log-session/SKILL.md` 절차에 따라 반드시 기록 문서를 자동 생성 또는 갱신한다.
  - *예외:* 파일 변경이나 테스트 실행이 없는 단순 개념 질문·코드 설명·구현 전 계획(`/plan`) 초안 확인 턴에서는 개발 일지(`docs/devlog/`) 및 `WORK_DASHBOARD.md` 갱신을 생략한다(대화 원문은 `Stop` 훅이 매 턴 `docs/chat-raw/`에 자동 백업함).
  - *세션 단위 누적 갱신(Upsert):* 동일 채팅 세션(`Conversation ID`) 내 후속 작업은 기존 `docs/devlog/YYYY-MM-DD-NN-주제.md`에 누적 갱신한다(완전히 새로운 독립 주제일 때만 새 순번 파일 생성).
- 모든 개발 일지(`docs/devlog/`)는 4가지 핵심 근거(요구사항/의도, 검토 대안 및 수정·기각 사유, 최종 변경 파일·로직, 검증 명령어·테스트·정량 수치)를 포함한다.
- 상세 측정 원문은 `docs/benchmarks/`, 주요 아키텍처 결정(전환 임계점 포함)은 `docs/adr/`에 분리 기록한다.
- 기록 문서에는 API 키, 토큰, 비밀번호, `.env` 실제 값 등 민감 정보를 절대 포함하지 않는다.
- **문서 톤·단계 표기:** 일정에 종속된 주 단위 라벨 대신 마일스톤 단계(`Phase 0`, `Stage A~D`, `Stage 1~8`)와 버전 태그를 사용하고, 모든 문서는 특정 평가·지원 목적을 드러내지 않는 자연스러운 기술 프로젝트 어조로 작성한다.

## 6. 정량 성능 증명 · 실측 신뢰도 규칙 (Always-On)
- 상세 규칙: [`.agents/rules/engineering-evidence-and-perf.md`](.agents/rules/engineering-evidence-and-perf.md), 실험 매트릭스: [`docs/benchmarks/EXPERIMENTS_MATRIX.md`](docs/benchmarks/EXPERIMENTS_MATRIX.md), 결정 기록: [`docs/adr/`](docs/adr/).
- **실측 환경 고정:** Docker Compose `profiles`(`app`/`loadtest`/`observability`) 분리, 컨테이너 `cpus`/`memory` 및 JVM `-Xmx` 상한 명시, Swap 사용량 확인으로 측정 왜곡을 차단한다.
- **실DB·관측성 강제:** 통합 테스트는 **H2 금지 + `Testcontainers`(PostgreSQL 16 + Redis 7)**를 사용하고, `OpenTelemetry` Span 추적으로 구간별 병목을 분리한다.
- **정량 인과 증명:** 성능·인덱스·캐시·배치 변경은 `EXP-01`~`EXP-06` 기준 동일 조건 **Before → After** 실측과 `EXPLAIN (ANALYZE, BUFFERS)`(`Shared Hit` vs `Shared Read`) 발췌를 `docs/benchmarks/`에 저장하고, `docs/devlog/`는 **가설 → 지표 → 실패/수정** 엔지니어링 로그로 정리한다.
