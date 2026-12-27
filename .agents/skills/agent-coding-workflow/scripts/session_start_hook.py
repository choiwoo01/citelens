#!/usr/bin/env python3
"""Antigravity SessionStart hook injecting CiteLens Agent-First governance context."""

from __future__ import annotations

import json
from pathlib import Path
import sys
from typing import Any


def build_startup_message(repo_root: Path) -> str:
    index_path = repo_root / "docs" / "code-map" / "INDEX.json"
    comp_count = 0
    feat_count = 0
    edge_count = 0
    if index_path.is_file():
        try:
            data = json.loads(index_path.read_text(encoding="utf-8"))
            summary = data.get("summary") or {}
            comp_count = int(summary.get("component_count", 0) or 0)
            feat_count = int(summary.get("feature_count", 0) or 0)
            edge_count = int(summary.get("edge_count", 0) or 0)
        except Exception:
            pass

    audit_line = ""
    try:
        tracker_dir = repo_root / ".agents" / "skills" / "adversarial-audit" / "scripts"
        if tracker_dir.is_dir():
            if str(tracker_dir) not in sys.path:
                sys.path.insert(0, str(tracker_dir))
            import audit_tracker  # noqa: E402

            status = audit_tracker.evaluate_audit_status(repo_root)
            c = status["counts"]
            t = status["thresholds"]
            short_hash = (status.get("last_audited_commit") or "")[:7]
            if status.get("ledger_errors"):
                audit_line = f"\n- [AUDIT LEDGER ERROR] 감사 원장 검증 실패: {'; '.join(status['ledger_errors'])}"
            elif status.get("audit_due"):
                reasons = ", ".join(status["due_reasons"])
                audit_line = (
                    f"\n- [AUDIT DUE] 주기적 적대적 감사 필요 ({reasons}) — "
                    "'.agents/skills/adversarial-audit/SKILL.md' 절차로 전면 불신 감사를 실행하세요."
                )
            else:
                audit_line = (
                    f"\n- 주기적 적대적 감사 상태: 정상 "
                    f"(기준 커밋 {short_hash}, 커밋 {c['prod_commits']}/{t['max_prod_commits']} · "
                    f"파일 {c['prod_files']}/{t['max_prod_files']} · "
                    f"줄 {c['prod_lines']}/{t['max_prod_lines']} · "
                    f"고위험 {c['high_risk_files']}/{t['max_high_risk_files']})"
                )
    except Exception as exc:
        audit_line = f"\n- [AUDIT CHECK ERROR] 감사 상태 확인 실패: {exc.__class__.__name__}: {exc}"

    return (
        "[CiteLens Agent-First Governance Active]\n"
        f"- 현재 코드 맵 현황: 컴포넌트 {comp_count}개 / Feature {feat_count}개 / 의존 엣지 {edge_count}개 (`docs/code-map/INDEX.json`)."
        f"{audit_line}\n"
        "- 필수 절차:\n"
        "  1. 코드 탐색·수정 전 `python3 .agents/skills/agent-coding-workflow/scripts/query_index.py` (`--req`, `--feature`, `--impact`)로 영향 범위를 먼저 확인한다.\n"
        "  2. 프로덕션 코드는 `.agents/rules/agent-oop-architecture.md` (Hexagonal + 1-UseCase-1-Handler + 순수 Domain + `@citelens-*` 헤더 + 크기 상한)을 준수한다. 위반 시 `PreToolUse` 훅이 즉시 `deny` 차단한다.\n"
        "  3. 작업 후 코드 문서 카드(`docs/code-map/modules/<feature>/<ID>.md`) 갱신 → `index_codebase.py --sync` → `validate_code_rules.py --strict` 통과를 완료한다.\n"
        "  4. 파일 변경·테스트가 있는 모든 턴은 루트 `WORK_DASHBOARD.md`와 `docs/devlog/`(세션 ID 누적 Upsert)를 함께 갱신한다(`Stop` 훅이 누락을 검사함)."
    )


def main() -> int:
    try:
        raw = sys.stdin.read()
        payload: dict[str, Any] = json.loads(raw) if raw.strip() else {}
        ws_paths = payload.get("workspacePaths") or []
        repo_root = (
            Path(str(ws_paths[0])).expanduser().resolve()
            if ws_paths
            else Path(__file__).resolve().parents[4]
        )
        msg = build_startup_message(repo_root)
        result = {"injectSteps": [{"systemMessage": {"systemMessage": msg}}]}
    except Exception:
        result = {"injectSteps": []}

    sys.stdout.write(json.dumps(result, ensure_ascii=False) + "\n")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
