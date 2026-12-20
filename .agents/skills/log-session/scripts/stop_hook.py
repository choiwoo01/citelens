#!/usr/bin/env python3
"""Antigravity Stop Lifecycle Hook for CiteLens.

Runs automatically at the end of every agent turn (.agents/hooks.json -> Stop):
1. Always syncs the latest masked raw chat transcript to docs/chat-raw/ (zero LLM tokens, zero data loss even if IDE closes).
2. Checks if the current turn modified project files or ran test/benchmark commands WITHOUT updating docs/devlog/.
   If forgotten, emits {"decision": "continue", "reason": "..."} once per user turn so the agent logs the work automatically.
"""

from __future__ import annotations

import datetime as dt
import json
from pathlib import Path
import re
import sys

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
    short_id = (conv_id[:8] if conv_id else "local")
    today = dt.date.today().isoformat()

    if matched_slug:
        slug = matched_slug
        # Clean up temporary unnamed session dump if promoted to a named devlog slug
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


def current_turn_needs_devlog(
    repo_root: Path,
    entries: list[dict],
) -> tuple[bool, int]:
    last_user_idx = -1
    last_user_step = -1
    for idx, entry in enumerate(entries):
        if entry.get("source") == "USER_EXPLICIT" and entry.get("type") == "USER_INPUT":
            last_user_idx = idx
            last_user_step = int(entry.get("step_index", idx))

    turn_entries = entries[last_user_idx + 1 :] if last_user_idx >= 0 else entries
    devlog_dir = repo_root / "docs" / "devlog"
    chat_raw_dir = repo_root / "docs" / "chat-raw"

    work_performed = False
    devlog_updated = False

    for entry in turn_entries:
        for tc in entry.get("tool_calls") or []:
            name = tc.get("name") or ""
            args = tc.get("args") or {}

            if name == "ask_question":
                # Agent paused to clarify requirements; don't force devlog mid-question
                return False, last_user_step

            if name in ("write_file", "edit_file"):
                raw_path = str(args.get("Path") or "").strip()
                if not raw_path:
                    continue
                target = Path(raw_path)
                if not target.is_absolute():
                    target = (repo_root / target).resolve()

                if is_within(target, devlog_dir):
                    devlog_updated = True
                elif is_within(target, repo_root) and not is_within(target, chat_raw_dir):
                    work_performed = True

            elif name == "run_command":
                cmd = str(args.get("CommandLine") or "")
                if TEST_OR_BENCH_RE.search(cmd):
                    work_performed = True

    return (work_performed and not devlog_updated), last_user_step


def already_reminded_for_step(payload: dict, conv_id: str, user_step: int) -> bool:
    artifact_dir = str(payload.get("artifactDirectoryPath") or "").strip()
    if artifact_dir:
        state_dir = Path(artifact_dir).expanduser() / "scratch"
    else:
        state_dir = Path("/tmp")
    state_dir.mkdir(parents=True, exist_ok=True)
    safe_id = re.sub(r"[^A-Za-z0-9_.-]", "_", conv_id or "default")
    state_file = state_dir / f".citelens_autolog_{safe_id}.json"

    last_step = None
    if state_file.is_file():
        try:
            data = json.loads(state_file.read_text(encoding="utf-8"))
            last_step = data.get("lastRemindedUserStep")
        except Exception:
            last_step = None

    if last_step == user_step:
        return True

    try:
        state_file.write_text(
            json.dumps({"lastRemindedUserStep": user_step}),
            encoding="utf-8",
        )
    except Exception:
        pass
    return False


def handle_stop(payload: dict, repo_root: Path) -> dict:
    conv_id, log_path = resolve_transcript_file(payload)
    entries = list(export_session.iter_jsonl(log_path)) if log_path else []

    # 1. Always auto-sync raw chat backup (zero tokens, works even on read-only Q&A turns)
    try:
        sync_raw_transcript(repo_root=repo_root, conv_id=conv_id, entries=entries)
    except Exception:
        pass

    # 2. Check fast exit guards so we never loop or interrupt canceled/errored/busy runs
    if payload.get("continuationActive") or int(payload.get("executionNum", 0) or 0) > 0:
        return {"decision": "stop"}
    if payload.get("terminationReason", "NO_TOOL_CALL") != "NO_TOOL_CALL":
        return {"decision": "stop"}
    if not payload.get("fullyIdle", True):
        return {"decision": "stop"}
    if not entries:
        return {"decision": "stop"}

    # 3. Check if project edits or test/benchmark runs occurred without updating docs/devlog/
    needs_log, user_step = current_turn_needs_devlog(repo_root=repo_root, entries=entries)
    if not needs_log:
        return {"decision": "stop"}

    if already_reminded_for_step(payload=payload, conv_id=conv_id, user_step=user_step):
        return {"decision": "stop"}

    return {
        "decision": "continue",
        "reason": (
            "[CiteLens Auto-Log Hook] 이번 턴에 프로젝트 파일 변경 또는 테스트/벤치마크 실행이 있었으나 "
            "docs/devlog/ 기록이 아직 갱신되지 않았습니다. .agents/skills/log-session/SKILL.md 규칙에 따라 "
            f"현재 세션(Conversation ID: {conv_id or 'current'})의 개발 일지(docs/devlog/)와 해당 시 "
            "docs/benchmarks/, docs/adr/를 생성·누적 갱신한 뒤 사용자에게 최종 응답하세요."
        ),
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
