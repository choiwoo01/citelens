# [2026-12-27-01] 주기적 전면 불신(Assume-Broken) 적대적 감사 정책 · 추적기 · 훅 · CI 구축

- **작성일:** 2026-12-27
- **세션 ID:** `0c4152a0-1db8-41a4-a24e-ed48c2bcfddf`
- **대상 버전 / 마일스톤:** 거버넌스 보강 (`v2.1` → `Stage 3` 착수 전)
- **관련 요구사항:** `NFR-06`
- **관련 감사 리포트:** [`2026-12-27-01-periodic-adversarial-audit-policy.md`](../audits/2026-12-27-01-periodic-adversarial-audit-policy.md)

---

## 1. 작업 목표
- 변동이 있는 모든 코드·SQL·설정·계약·테스트·문서를 "신뢰할 수 없고 결함이 숨어 있다(Assume-Broken)"는 전제로 주기적으로 강도 높게 감사하고, 독립 실행 증거로 오류 없음을 증명하도록 상시 규칙·스킬·훅·Git/CI 게이트를 구축한다.

## 2. 채팅 Q&A 및 가설 기반 엔지니어링 로그

1. **[설계 — 3계층 주기적 감사 & 자동 원장 추적]**
   - **요구사항:** 주기적 감사가 구호에 머물지 않도록 기계적으로 도래 시점을 추적·차단해야 함.
   - **결정:** `docs/audits/AUDIT_LEDGER.json`을 기준으로 프로덕션 커밋 `>= 3`, 변경 파일 `>= 6`, 변경 줄 `>= 250`, 고위험 경로 `>= 1` 중 하나 도달 시 `[AUDIT DUE]`를 발동하는 `audit_tracker.py`와 전용 스킬 `.agents/skills/adversarial-audit/SKILL.md`를 신설하고, `SessionStart`/`Stop`/`.githooks/pre-commit`/`.github/workflows/ci.yml`에 연결했다.
2. **[자체 도그푸딩 감사 — 독립 서브에이전트로 18건 결함(`F-01`~`F-18`) 발견 및 수정]**
   - **가설 (Hypothesis):** 새로 작성한 감사 도구 자체에도 fail-open·경로 파싱·우회 취약점이 숨어 있을 수 있다.
   - **관측 지표 / 발견 결함:** 읽기 전용 독립 서브에이전트(`Adversarial Diff Auditor`) 반증 감사와 자체 회귀 테스트로 총 `18건`(HIGH 5 / MED 7 / LOW 6)을 포착했다. 대표적으로 CI `actions/checkout@v4` shallow clone(`fetch-depth: 1`) 실패(`F-01`), git brace rename/한글 경로 손상(`F-02`), `docs/audits/` 임의 파일 생성 우회(`F-03`), `--validate-ledger` 누락 시 fail-open(`F-04`), `--base` 무효 ref fail-open(`F-05`), `cmd_record`의 `--untracked-files=normal` 디렉터리 축약(`F-18`).
   - **수정 결과:** `8b75333`에서 `18건` 전량 수정 후 회귀 테스트(`ALL 18 ADVERSARIAL AUDIT FIX VERIFICATIONS PASSED!`)로 미해결 `0건`을 증명했다.

## 3. 구현 및 변경 내역
- **신규:**
  - `.agents/skills/adversarial-audit/SKILL.md`
  - `.agents/skills/adversarial-audit/resources/audit-report-template.md`
  - `.agents/skills/adversarial-audit/scripts/audit_tracker.py` (`831줄`, `100755`)
  - `docs/audits/AUDIT_LEDGER.json`
  - `docs/audits/2026-12-27-01-periodic-adversarial-audit-policy.md`
- **수정:**
  - `.agents/rules/zero-trust-stage-audit.md` (Assume-Broken 원칙 · Tier 1~3 · 7대 공격 축 · 9대 체크리스트)
  - `GEMINI.md`, `.agents/skills/agent-coding-workflow/SKILL.md`
  - `.agents/skills/agent-coding-workflow/scripts/session_start_hook.py`
  - `.agents/skills/log-session/scripts/stop_hook.py`
  - `.githooks/pre-commit`, `.github/workflows/ci.yml` (`fetch-depth: 0` 포함)
  - `WORK_DASHBOARD.md` (`28차`)

## 4. 검증 및 수치 (테스트 기록)
- **실행 명령어:**
  ```bash
  python3 .agents/skills/agent-coding-workflow/scripts/validate_code_rules.py --strict
  python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --check
  python3 .agents/skills/adversarial-audit/scripts/audit_tracker.py check --validate-ledger --strict-due
  ```
- **결과:**
  - 독립 감사 `F-01`~`F-18`: **`18건` 발견 → `18건` 수정 → `0건` 미해결**
  - 코드 규칙·양방향 인덱스: **`192/192` 위반 `0건`, 드리프트 `0건`**
  - Python AST 및 18종 적대적 회귀 테스트: **전체 통과**
  - 감사 원장 기록 및 재검사: `audit_tracker.py record` 완료 후 `check --validate-ledger --strict-due` 종료 코드 `0` 확인 (`기준 8b75333 | 커밋 0/3, 파일 0/6, 줄 0/250, 고위험 0/1`)

## 5. 다음 작업 (Next Step)
- [ ] **`Stage 3 (v2.2)`** 착수 — `App.tsx` 사전 분리, `V9` 인용 문맥·입장(`M-03`), `MainPathAnalyzer`(SPC), `RelatedWorks`, `RetractionBlastRadius`, Evidence Jump Drawer (구현 중 임계점 도달마다 `adversarial-audit` 수행)
