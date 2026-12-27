# [2026-12-27-01] 적대적 차분 감사 리포트: 주기적 전면 불신 감사 정책 · 도구 · 훅 · CI

- **감사 일시:** 2026-12-27 11:30+09:00
- **기준 커밋 (`last_audited_commit`):** `db6d52ea5e0036506d6427f7c785f11d59aaa9d5`
- **대상 커밋 (`HEAD`):** `8b753333465a3a846efa7c1d83aa531c1489ef6a` (`9b3ceaf` + 수정 커밋 `8b75333`)
- **발동 사유:** `high_risk_files 6 >= 1`, `prod_lines 950 >= 250`
- **검토 원칙:** 전면 불신 (`Assume-Broken / Guilty-Until-Proven-Innocent`) — 모든 변동 파일 100% 대상, 읽기 전용 독립 서브에이전트 반증 감사 + 자체 회귀 검증

---

## 1. 감사 범위 (100% Diff Coverage)

| 구분 | 파일 수 | 변경 줄 수 (`+add/-del`, `8b75333` 기준) | 비고 |
| --- | ---: | ---: | --- |
| High-Risk | `6` | `+945/-16` | 규칙, 추적 스크립트, 훅 2종, `pre-commit`, CI |
| Production | `0` | `+0/-0` | 이번 변경은 거버넌스·감사 체계 전용 |
| Tests | `0` | `+0/-0` | 인라인 Python 적대적 회귀 검증으로 실실행 |
| Docs / Config | `4` | `+114/-4` | 스킬 2종, 리포트 템플릿, `GEMINI.md` |

- `audit_tracker.py scope` 대상 파일 누락: **0건**

## 2. 전면 불신 공격 매트릭스 (Assume-Broken Proof Matrix)

| 대상 파일 | 위험 등급 | 가정한 결함 (공격 시나리오 / 축) | 검증 방법 | 실실행 증거 | 판정 |
| --- | --- | --- | --- | --- | --- |
| `.agents/rules/zero-trust-stage-audit.md` | `HIGH` | 축5/7: 규칙 문구·임계점·링크 불일치 및 불필요한 일정/평가 표현 혼입 | 독립 서브에이전트 전수 열독 + 상대 링크 스캔 | 상대 링크 깨짐 `0건`, 7대 공격 축·9대 체크리스트·Tier 1~3 일치 | `PASS` |
| `.agents/skills/adversarial-audit/scripts/audit_tracker.py` | `HIGH` | 축5/7: CI shallow clone, brace rename/UTF-8 경로 파손, `--validate-ledger` 미지정 fail-open, `--base` 무효 ref fail-open, `is_high_risk_file` 누락, 원장 임계값 약화, git 종료코드 무시, 섹션3 누락, `cmd_record` dirty/rewind/비원자 쓰기, `ClockConfig` 오탐, `test_etl_pipeline.py` 오분류, `..` 우회, symlink hang, `--untracked-files=normal` 디렉터리 축약 | 독립 서브에이전트 반증 + 18종 자동 회귀 테스트 | `F-02`, `F-04`~`F-08`, `F-10`~`F-14`, `F-16`~`F-18` 식별 및 수정 후 `ALL 18 ADVERSARIAL AUDIT FIX VERIFICATIONS PASSED!` | `FIXED` |
| `.agents/skills/agent-coding-workflow/scripts/session_start_hook.py` | `HIGH` | 축3/5/7: 예외 삼킴으로 감사 상태 가시성 소실, JSON 계약 손상 | 독립 서브에이전트 + stdin 파이프 실행 | `F-15` 예외 경고 라인 출력 수정, `[AUDIT DUE]` JSON 정상 반환 | `FIXED` |
| `.agents/skills/log-session/scripts/stop_hook.py` | `HIGH` | 축3/5/7: `docs/audits/` 임의 파일 생성으로 게이트 우회, `run_command` 고위험 편집·`scripts/*.py`·단독 원장 수정 누락, 예외 삼킴 | 독립 서브에이전트 + `handle_stop` / `current_turn_analysis` 회귀 | `F-03`, `F-09`, `F-15` 수정 후 scratch 우회 차단(`continue`, `audit_due=false` 요구) 및 3종 탐지 통과 | `FIXED` |
| `.githooks/pre-commit` | `HIGH` | 축3/5/7: 원장 손상 시 커밋 통과 여부, 실행 권한 | 실제 `git commit` 훅 실행 | `100755`, `core.hooksPath=.githooks`, 2회 커밋 모두 `audit_tracker.py check --validate-ledger` 정상 동작 | `PASS` |
| `.github/workflows/ci.yml` | `HIGH` | 축5/7: `actions/checkout@v4` 기본 `fetch-depth: 1`로 `git cat-file -e` 실패 및 전 잡 차단 | 독립 서브에이전트 + YAML 검사 | `F-01` 식별 → `fetch-depth: 0` 반영 완료 | `FIXED` |
| `.agents/skills/adversarial-audit/SKILL.md` | `LOW` | 축5/7: `AUDIT_DUE` 표기 불일치, 링크 오류 | 독립 서브에이전트 + 링크 검사 | `F-17` `[AUDIT DUE]` 및 `--validate-ledger` 표기 정합화 | `FIXED` |
| `.agents/skills/adversarial-audit/resources/audit-report-template.md` | `LOW` | 축5/7: 필수 섹션 5개 마커와 `audit_tracker.py` 검증 불일치 | 마커 대조 | `## 1`~`## 5` 전 항목 `REQUIRED_REPORT_MARKERS`와 1:1 일치 | `PASS` |
| `.agents/skills/agent-coding-workflow/SKILL.md` | `LOW` | 축5/7: 맨 `audit_tracker.py check` 안내 및 표기 불일치 | 독립 서브에이전트 + diff 확인 | `F-04`/`F-17` `--validate-ledger` 및 `[AUDIT DUE]` 반영 완료 | `FIXED` |
| `GEMINI.md` | `LOW` | 축5/7: Always-On 요약·스킬·훅·Git 훅 링크 불일치 | 독립 서브에이전트 + 상대 링크 스캔 | 깨진 링크 `0건`, 4중 강제 메커니즘 실제 파일과 일치 | `PASS` |

## 3. 발견 결함 및 수정 재검증 (Findings & Re-verification)

- **발견 결함 수 / 수정 완료 수 / 미해결 수:** `18 / 18 / 0`

| ID | 대상 파일 | 심각도 | 결함 내용 | 수정 조치 | 재검증 증거 |
| --- | --- | --- | --- | --- | --- |
| `F-01` | `.github/workflows/ci.yml` | `HIGH` | `actions/checkout@v4` shallow clone(`depth=1`)으로 `last_audited_commit` 검증 실패 | `fetch-depth: 0` 추가 | `ci.yml` 검증 통과 |
| `F-02` | `audit_tracker.py` | `HIGH` | `_parse_numstat()` brace rename 및 한글 quotepath 손상 | `-c core.quotepath=false diff -z --numstat` + NUL 파싱 | brace rename·공백·한글 경로 파싱 통과 |
| `F-03` | `stop_hook.py` | `HIGH` | `docs/audits/` 임의 파일 생성만으로 `audit_due` 게이트 우회 | `audit_status["audit_due"]`가 `False`일 때만 통과 | `scratch_note.md` 우회 시 `continue` 확인 |
| `F-04` | `audit_tracker.py`, `agent-coding-workflow/SKILL.md` | `HIGH` | `--validate-ledger` 미지정 시 원장 누락/손상을 `exit 0`으로 통과 | `cmd_check` 무조건 fail-closed(`exit 1`) | 손상/누락 디렉터리 `check` `exit 1` |
| `F-05` | `audit_tracker.py` | `HIGH` | `scope --base <invalid>`가 빈 결과와 `exit 0` 반환 | `not status["ok"]` 검사 및 에러 반환(`exit 1`) | `scope --base nonexistent_ref_xyz` `exit 1` |
| `F-06` | `audit_tracker.py` | `MED` | `.agents/hooks.json`, `build.gradle.kts`, `package.json`, `compose.yml`, `application.properties`, `scripts/*.sql`, `.agents/skills/*/scripts/*.sh` 고위험 누락 | `is_high_risk_file()` 범위 확장 | 7개 케이스 전부 `True` |
| `F-07` | `audit_tracker.py` | `MED` | 임계값 약화(`999`), bool(`False`), 음수, `schema_version`, `last_audited_at`, `history` 일관성 미검증 | `_validate_thresholds()`(1..기본 상한) 및 전체 원장 스키마 검증 | 6종 변조 원장 전부 거부 |
| `F-08` | `audit_tracker.py` | `MED` | git 명령 종료 코드 및 조상 관계(`merge-base --is-ancestor`) 미검사 | 모든 git 호출 `returncode` 확인 및 `-m` + 조상 검증 | 실패 시 `ok=False`, fail-closed |
| `F-09` | `stop_hook.py` | `MED` | `run_command` 고위험 수정, `scripts/*.py`, 단독 `AUDIT_LEDGER.json` 수정 누락 | `PROD_CMD_RE` 확장, `is_production_code`·`ledger_touched` 연결 | 3종 시나리오 탐지 통과 |
| `F-10` | `audit_tracker.py` | `MED` | `REQUIRED_REPORT_MARKERS`에 `## 3. 발견 결함 및 수정 재검증` 누락 | 5개 섹션 전부 필수화 + `.md` 확장자 강제 | 섹션 3 누락/JSON 리포트 거부 |
| `F-11` | `audit_tracker.py` | `MED` | `cmd_record()` 미커밋 파일, 커밋 되감기, 빈 summary, 비-리스트 history, 비원자 쓰기 미방어 | `--allow-dirty` 기본 차단, 조상 검증, summary·history 검증, `os.replace` 원자 기록 | 4종 차단 + 정상 기록 `exit 0` |
| `F-12` | `audit_tracker.py` | `LOW` | `ClockConfig.java`·`AuthorLens.java` 부분 문자열 오탐 | CamelCase/토큰 경계 매칭(`_matches_high_risk_name`) | 오탐 0건, 실제 Lock/DryRun/RateLimiter/Auth 탐지 |
| `F-13` | `audit_tracker.py` | `LOW` | `scripts/etl/test_etl_pipeline.py`·`migration/README.md` `production` 오분류 | `is_test_file` 선행 및 접두/접미 패턴 정밀화 | `test_etl_pipeline.py`=test, `backtest.py`=prod, `README.md`=doc |
| `F-14` | `audit_tracker.py` | `LOW` | `is_audit_metadata_only()`가 `..` 경로 미정규화 | `posixpath.normpath` 적용 | `docs/audits/../backend/...` → `False` |
| `F-15` | `session_start_hook.py`, `stop_hook.py` | `LOW` | `audit_tracker` import/실행 예외 시 무음 비활성화 | 경고 라인/이슈 메시지로 명시 표면화 | 코드 확인 및 AST 검증 완료 |
| `F-16` | `audit_tracker.py` | `LOW` | 미추적 symlink(`/dev/zero`) 무한 읽기 및 없는 `--repo-root` traceback | `is_symlink()`/`is_file()` 및 `repo_root.is_dir()` 가드 | symlink 0줄 처리, 없는 경로 `exit 1` |
| `F-17` | `SKILL.md` 2종 | `LOW` | `AUDIT_DUE` vs `[AUDIT DUE]` 표기 차이 | `[AUDIT DUE]` 및 `--validate-ledger` 통일 | 양쪽 파일 대조 확인 |
| `F-18` | `audit_tracker.py` | `MED` | `cmd_record`의 `git status --untracked-files=normal`이 미추적 `docs/audits/`를 `docs`로 축약해 정상 리포트 작성 상태에서도 오차단 | `--untracked-files=all`로 변경 | 자체 회귀 테스트 통과 (`exit 0`) |

## 4. 독립 실행 증거 (Independent Execution Evidence)

```text
# 1. 읽기 전용 서브에이전트(Adversarial Diff Auditor) 독립 감사 (커밋 9b3ceaf vs db6d52e)
→ 17건(HIGH 5 / MED 6 / LOW 6) 검증 결함 식별 및 수정

# 2. 수정 후 18종 자동 회귀 테스트 (F-01..F-18)
ALL 18 ADVERSARIAL AUDIT FIX VERIFICATIONS PASSED!
[OK] CiteLens 코드 규칙·문서·인덱스 검증 통과 (프로덕션 파일 192개, 등록 컴포넌트 192개)
[OK] 코드 인덱스·문서 AUTO-INDEX·대시보드 메트릭이 모두 최신 상태입니다.
AST OK

# 3. Git pre-commit 통과 및 커밋 이력
[main 9b3ceaf] chore(governance): add periodic Assume-Broken adversarial audit policy and tracker
[main 8b75333] fix(governance): resolve 18 adversarial audit findings F-01..F-18
```

## 5. 최종 판정

- **미해결 결함:** `0건` (`18/18` 수정·재검증 완료)
- **결론:** `APPROVED` (모든 변동 파일이 반증 공격 및 독립 실행 증거를 통과함)
