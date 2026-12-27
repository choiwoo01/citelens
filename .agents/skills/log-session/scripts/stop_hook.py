#!/usr/bin/env python3
"""Antigravity Stop Lifecycle Hook for CiteLens.

Runs automatically at the end of every agent turn (.agents/hooks.json -> Stop):
1. Always syncs the latest masked raw chat transcript to docs/chat-raw/ (zero LLM tokens).
2. Checks if the current turn performed project work or tests/benchmarks:
   - Verifies production code rules, code docs, bidirectional dependencies & index sync
     (via validate_code_rules.validate_workspace) when prod code touched or INDEX.json exists.
   - Verifies root WORK_DASHBOARD.md was updated.
   - Verifies docs/devlog/ was updated.
   If anything is missing or invalid, emits {"decision": "continue", "reason": "..."}
   (bounded to max 2 reminders per user turn to guarantee zero infinite loops).
"""

from __future__ import annotations

import datetime as dt
import json
from pathlib import Path
import re
import sys
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

import export_session  # noqa: E402

TEST_OR_BENCH_RE = re.compile(
    r"(?i)\b("
    r"gradlew|mvnw|mvn\s+(?:test|verify)|"
    r"npm\s+(?:run\s+)?test|pnpm\s+test|yarn\s+test|vitest|pytest|"
    r"k6\s+run|EXPLAIN\s*\(?\s*ANALYZE|flyway"
    r")\b"
)

PROD_CMD_RE = re.compile(
    r"(backend/src/main|frontend/src|scripts/|\.agents/rules/|\.agents/hooks\.json|\.githooks/|\.github/workflows/|docs/api/openapi\.yaml|docker-compose|compose\.yml)"
)
MAX_REMINDERS_PER_TURN = 2


def load_code_validator(repo_root: Path) -> Any | None:
    gov_scripts = repo_root / ".agents" / "skills" / "agent-coding-workflow" / "scripts"
    if not gov_scripts.is_dir():
        return None
    if str(gov_scripts) not in sys.path:
        sys.path.insert(0, str(gov_scripts))
    try:
        import validate_code_rules  # noqa: E402

        return validate_code_rules
    except Exception:
        return None


def load_audit_tracker(repo_root: Path) -> tuple[Any | None, str | None]:
    tracker_scripts = repo_root / ".agents" / "skills" / "adversarial-audit" / "scripts"
    if not tracker_scripts.is_dir():
        return None, f"감사 추적기 경로가 없습니다: {tracker_scripts}"
    if str(tracker_scripts) not in sys.path:
        sys.path.insert(0, str(tracker_scripts))
    try:
        import audit_tracker  # noqa: E402

        return audit_tracker, None
    except Exception as exc:
        return None, f"audit_tracker 로드 실패: {exc.__class__.__name__}: {exc}"


def resolve_transcript_file(payload: dict) -> tuple[str, Path | None]:
    conv_id = str(payload.get("conversationId") or "").strip()
    transcript_hint = str(payload.get("transcriptPath") or "").strip()

    if transcript_hint:
        hint_path = Path(transcript_hint).expanduser()
        full_sibling = hint_path.parent / "transcript_full.jsonl"
        if full_sibling.is_file():
            return conv_id or hint_path.parents[2].name, full_sibling
        if hint_path.is_file():
            return conv_id or hint_path.parents[2].name, hint_path

    try:
        brain_dir = export_session.resolve_brain_dir(conv_id or None)
        logs_dir = brain_dir / ".system_generated" / "logs"
        for name in ("transcript_full.jsonl", "transcript.jsonl"):
            candidate = logs_dir / name
            if candidate.is_file():
                return brain_dir.name, candidate
    except Exception:
        pass

    return conv_id, None


def find_session_devlog_slug(devlog_dir: Path, conv_id: str) -> str | None:
    if not conv_id or not devlog_dir.is_dir():
        return None
    matches: list[Path] = []
    for md_file in sorted(devlog_dir.glob("*.md")):
        try:
            head = md_file.read_text(encoding="utf-8")[:2000]
        except OSError:
            continue
        if conv_id in head:
            matches.append(md_file)
    return matches[-1].stem if matches else None


def sync_raw_transcript(repo_root: Path, conv_id: str, entries: list[dict]) -> None:
    if not entries:
        return
    raw_dir = repo_root / "docs" / "chat-raw"
    raw_dir.mkdir(parents=True, exist_ok=True)
    devlog_dir = repo_root / "docs" / "devlog"

    matched_slug = find_session_devlog_slug(devlog_dir, conv_id)
    short_id = conv_id[:8] if conv_id else "local"
    today = dt.date.today().isoformat()

    if matched_slug:
        slug = matched_slug
        for temp_file in raw_dir.glob(f"*-session-{short_id}-raw.md"):
            try:
                temp_file.unlink()
            except OSError:
                pass
    else:
        slug = f"{today}-session-{short_id}"

    out_path = raw_dir / f"{slug}-raw.md"
    markdown = export_session.render_raw_markdown(
        conv_id=conv_id or "unknown",
        entries=entries,
        include_tools=True,
    )
    out_path.write_text(markdown, encoding="utf-8")


def is_within(path: Path, parent: Path) -> bool:
    try:
        path.resolve().relative_to(parent.resolve())
        return True
    except ValueError:
        return False


def current_turn_analysis(
    repo_root: Path,
    entries: list[dict],
    vcr: Any | None,
    audit_tracker: Any | None = None,
) -> dict[str, Any]:
    last_user_idx = -1
    last_user_step = -1
    for idx, entry in enumerate(entries):
        if entry.get("source") == "USER_EXPLICIT" and entry.get("type") == "USER_INPUT":
            last_user_idx = idx
            last_user_step = int(entry.get("step_index", idx))

    turn_entries = entries[last_user_idx + 1 :] if last_user_idx >= 0 else entries
    devlog_dir = repo_root / "docs" / "devlog"
    audits_dir = repo_root / "docs" / "audits"
    chat_raw_dir = repo_root / "docs" / "chat-raw"
    dashboard_path = (repo_root / "WORK_DASHBOARD.md").resolve()

    work_performed = False
    prod_code_touched = False
    high_risk_touched = False
    ledger_touched = False
    audit_updated = False
    devlog_updated = False
    dashboard_updated = False

    for entry in turn_entries:
        for tc in entry.get("tool_calls") or []:
            name = tc.get("name") or ""
            args = tc.get("args") or {}

            if name == "ask_question":
                return {
                    "paused_for_question": True,
                    "work_performed": False,
                    "prod_code_touched": False,
                    "high_risk_touched": False,
                    "ledger_touched": False,
                    "audit_updated": False,
                    "devlog_updated": False,
                    "dashboard_updated": False,
                    "user_step": last_user_step,
                }

            if name in ("write_file", "edit_file"):
                raw_path = str(args.get("Path") or "").strip()
                if not raw_path:
                    continue
                target = Path(raw_path)
                if not target.is_absolute():
                    target = (repo_root / target).resolve()
                else:
                    target = target.resolve()

                if is_within(target, devlog_dir):
                    devlog_updated = True
                elif target == dashboard_path:
                    dashboard_updated = True
                elif is_within(target, audits_dir):
                    audit_updated = True
                    work_performed = True
                    if target.name == "AUDIT_LEDGER.json":
                        ledger_touched = True
                elif is_within(target, repo_root) and not is_within(target, chat_raw_dir):
                    work_performed = True
                    try:
                        rel_posix = target.relative_to(repo_root.resolve()).as_posix()
                    except ValueError:
                        rel_posix = ""
                    if rel_posix and (
                        (vcr is not None and vcr.classify_production_file(rel_posix) is not None)
                        or (audit_tracker is not None and audit_tracker.is_production_code(rel_posix))
                    ):
                        prod_code_touched = True
                    if audit_tracker is not None and rel_posix and audit_tracker.is_high_risk_file(rel_posix):
                        high_risk_touched = True

            elif name == "run_command":
                cmd = str(args.get("CommandLine") or "")
                if TEST_OR_BENCH_RE.search(cmd):
                    work_performed = True
                if PROD_CMD_RE.search(cmd):
                    work_performed = True
                    prod_code_touched = True
                    high_risk_touched = True

    return {
        "paused_for_question": False,
        "work_performed": work_performed,
        "prod_code_touched": prod_code_touched,
        "high_risk_touched": high_risk_touched,
        "ledger_touched": ledger_touched,
        "audit_updated": audit_updated,
        "devlog_updated": devlog_updated,
        "dashboard_updated": dashboard_updated,
        "user_step": last_user_step,
    }


def _reminder_state_file(payload: dict, conv_id: str) -> Path:
    artifact_dir = str(payload.get("artifactDirectoryPath") or "").strip()
    state_dir = (Path(artifact_dir).expanduser() / "scratch") if artifact_dir else Path("/tmp")
    state_dir.mkdir(parents=True, exist_ok=True)
    safe_id = re.sub(r"[^A-Za-z0-9_.-]", "_", conv_id or "default")
    return state_dir / f".citelens_autolog_{safe_id}.json"


def get_reminder_count(payload: dict, conv_id: str, user_step: int) -> int:
    state_file = _reminder_state_file(payload, conv_id)
    if not state_file.is_file():
        return 0
    try:
        data = json.loads(state_file.read_text(encoding="utf-8"))
        if data.get("lastUserStep") == user_step:
            return int(data.get("count", 0) or 0)
    except Exception:
        pass
    return 0


def increment_reminder_count(payload: dict, conv_id: str, user_step: int, current_count: int) -> None:
    state_file = _reminder_state_file(payload, conv_id)
    try:
        state_file.write_text(
            json.dumps({"lastUserStep": user_step, "count": current_count + 1}),
            encoding="utf-8",
        )
    except Exception:
        pass


def handle_stop(payload: dict, repo_root: Path) -> dict:
    conv_id, log_path = resolve_transcript_file(payload)
    entries = list(export_session.iter_jsonl(log_path)) if log_path else []

    # 1. Always auto-sync raw chat backup (zero tokens, works even on read-only Q&A turns)
    try:
        sync_raw_transcript(repo_root=repo_root, conv_id=conv_id, entries=entries)
    except Exception:
        pass

    # 2. Fast exit guards so canceled/errored/busy/over-limit turns stop cleanly
    if payload.get("terminationReason", "NO_TOOL_CALL") != "NO_TOOL_CALL":
        return {"decision": "stop"}
    if not payload.get("fullyIdle", True):
        return {"decision": "stop"}
    if int(payload.get("executionNum", 0) or 0) >= MAX_REMINDERS_PER_TURN:
        return {"decision": "stop"}
    if not entries:
        return {"decision": "stop"}

    vcr = load_code_validator(repo_root)
    audit_tracker, tracker_load_err = load_audit_tracker(repo_root)
    analysis = current_turn_analysis(
        repo_root=repo_root,
        entries=entries,
        vcr=vcr,
        audit_tracker=audit_tracker,
    )
    if analysis["paused_for_question"] or not analysis["work_performed"]:
        return {"decision": "stop"}

    issues: list[str] = []

    # 3. Validate production code rules, doc cards, dependencies & index sync
    index_exists = (repo_root / "docs" / "code-map" / "INDEX.json").is_file()
    should_validate_code = vcr is not None and (
        analysis["prod_code_touched"]
        or index_exists
        or bool(vcr.iter_production_files(repo_root))
    )
    if should_validate_code:
        try:
            result = vcr.validate_workspace(repo_root=repo_root, check_index=True)
            if not result["ok"]:
                preview = result["violations"][:8]
                bullet_lines = [
                    f"  - [{v['code']}] {v['file']}:{v['line']} — {v['message']}"
                    for v in preview
                ]
                extra = ""
                if len(result["violations"]) > len(preview):
                    extra = f"\n  - ... 외 {len(result['violations']) - len(preview)}건"
                issues.append(
                    f"코드 규칙·문서·인덱스 검증 실패 ({result['violationCount']}건):\n"
                    + "\n".join(bullet_lines)
                    + extra
                )
        except Exception as exc:
            issues.append(f"코드 규칙 검증 실행 오류: {exc}")

    # 3b. Periodic adversarial (Assume-Broken) audit gate
    if tracker_load_err is not None:
        issues.append(f"주기적 감사 추적기 로드 오류: {tracker_load_err}")
    elif analysis["prod_code_touched"] or analysis["high_risk_touched"] or analysis["ledger_touched"]:
        try:
            audit_status = audit_tracker.evaluate_audit_status(repo_root)
            if audit_status.get("ledger_errors"):
                err_lines = "\n".join(f"  - {e}" for e in audit_status["ledger_errors"])
                issues.append(f"감사 원장(`docs/audits/AUDIT_LEDGER.json`) 무결성 오류:\n{err_lines}")
            elif audit_status.get("audit_due"):
                reasons = ", ".join(audit_status["due_reasons"])
                issues.append(
                    f"주기적 적대적(Assume-Broken) 감사 임계점 도달 ({reasons}). "
                    "`python3 .agents/skills/adversarial-audit/scripts/audit_tracker.py scope`와 "
                    "`.agents/skills/adversarial-audit/SKILL.md` 절차로 전면 불신 감사를 수행하고 "
                    "`docs/audits/` 리포트 작성 후 `audit_tracker.py record`로 원장을 갱신해 `audit_due=false` 상태를 만드세요."
                )
        except Exception as exc:
            issues.append(f"주기적 감사 상태 확인 오류: {exc}")

    # 4. Require root WORK_DASHBOARD.md update
    if not analysis["dashboard_updated"]:
        issues.append(
            "루트 사용자 확인 문서(`WORK_DASHBOARD.md`)가 아직 갱신되지 않았습니다. "
            "요구사항 현황 및 작업 과정 타임라인을 최신화하세요."
        )

    # 5. Require docs/devlog/ update
    if not analysis["devlog_updated"]:
        issues.append(
            f"개발 일지(`docs/devlog/`)가 아직 갱신되지 않았습니다. "
            f"`.agents/skills/log-session/SKILL.md` 규칙에 따라 세션 ID(`{conv_id or 'current'}`)로 누적 갱신하세요."
        )

    if not issues:
        return {"decision": "stop"}

    user_step = analysis["user_step"]
    reminder_count = get_reminder_count(payload=payload, conv_id=conv_id, user_step=user_step)
    if reminder_count >= MAX_REMINDERS_PER_TURN:
        return {"decision": "stop"}

    increment_reminder_count(
        payload=payload,
        conv_id=conv_id,
        user_step=user_step,
        current_count=reminder_count,
    )

    reason_lines = [
        f"[CiteLens Auto-Gate Hook ({reminder_count + 1}/{MAX_REMINDERS_PER_TURN})] "
        "작업을 종료하기 전 아래 누락·위반 항목을 모두 보완하세요:",
    ]
    for idx, issue in enumerate(issues, start=1):
        reason_lines.append(f"{idx}. {issue}")

    return {
        "decision": "continue",
        "reason": "\n".join(reason_lines),
    }


def main() -> int:
    try:
        raw = sys.stdin.read()
        payload = json.loads(raw) if raw.strip() else {}
        repo_root = Path(__file__).resolve().parents[4]
        result = handle_stop(payload=payload, repo_root=repo_root)
    except Exception:
        result = {"decision": "stop"}

    sys.stdout.write(json.dumps(result, ensure_ascii=False) + "\n")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
