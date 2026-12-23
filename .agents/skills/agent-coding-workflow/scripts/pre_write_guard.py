#!/usr/bin/env python3
"""Antigravity PreToolUse hook enforcing CiteLens OOP, layer, size, and header rules.

Blocks write_file / edit_file on production code BEFORE the file is written if any
static rule violation is detected. Strict camelCase protojson stdout contract.
"""

from __future__ import annotations

import json
from pathlib import Path
import sys
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

import validate_code_rules as vcr  # noqa: E402


def resolve_repo_root(payload: dict[str, Any], target_raw: str) -> tuple[Path, str | None]:
    candidates: list[Path] = []
    for ws in payload.get("workspacePaths") or []:
        if ws:
            candidates.append(Path(str(ws)).expanduser().resolve())
    candidates.append(Path(__file__).resolve().parents[4])

    target = Path(target_raw).expanduser()
    if target.is_absolute():
        target_resolved = target.resolve()
        for root in candidates:
            try:
                rel = target_resolved.relative_to(root).as_posix()
                return root, rel
            except ValueError:
                continue
        return candidates[0], None
    return candidates[0], vcr.normalize_rel_path(target_raw)


def simulate_content(tool_name: str, args: dict[str, Any], abs_path: Path) -> str | None:
    if tool_name == "write_file":
        content = args.get("Content")
        if content is None:
            return None
        content_str = str(content)
        if args.get("Append") and abs_path.is_file():
            try:
                return abs_path.read_text(encoding="utf-8") + content_str
            except OSError:
                return content_str
        return content_str

    if tool_name == "edit_file":
        if not abs_path.is_file():
            return None
        try:
            text = abs_path.read_text(encoding="utf-8")
        except OSError:
            return None
        edits = args.get("Edits")
        if isinstance(edits, list) and edits:
            updated = text
            for edit in edits:
                if not isinstance(edit, dict):
                    return None
                target = edit.get("Target")
                replacement = edit.get("Replacement", "")
                if not isinstance(target, str) or target not in updated:
                    return None
                updated = updated.replace(target, str(replacement))
            return updated
        target = args.get("Target")
        if not isinstance(target, str) or target not in text:
            return None
        replacement = args.get("Replacement", "")
        return text.replace(target, str(replacement))

    return None


def handle_pre_tool_use(payload: dict[str, Any]) -> dict[str, Any]:
    tool_call = payload.get("toolCall") or {}
    tool_name = str(tool_call.get("name") or "")
    if tool_name not in ("write_file", "edit_file"):
        return {"decision": "allow"}

    args = tool_call.get("args") or {}
    target_raw = str(args.get("Path") or "").strip()
    if not target_raw:
        return {"decision": "allow"}

    repo_root, rel_posix = resolve_repo_root(payload, target_raw)
    if not rel_posix or vcr.classify_production_file(rel_posix) is None:
        return {"decision": "allow"}

    abs_path = Path(target_raw).expanduser()
    if not abs_path.is_absolute():
        abs_path = (repo_root / rel_posix).resolve()

    simulated = simulate_content(tool_name, args, abs_path)
    if simulated is None:
        return {"decision": "allow"}

    violations = vcr.validate_file_content(rel_posix, simulated)
    if not violations:
        return {"decision": "allow"}

    lines = [
        f"[CiteLens Pre-Write Code Guard] '{rel_posix}' 저장이 차단되었습니다 ({len(violations)}건 위반).",
        "Agent-First OOP 및 코드 인덱싱 규칙(.agents/rules/)을 충족하도록 수정 후 다시 작성하세요:",
    ]
    for idx, v in enumerate(violations, start=1):
        lines.append(f"{idx}. [{v['code']}] L{v['line']}: {v['message']}")
    lines.append("템플릿 참조: .agents/skills/agent-coding-workflow/resources/")
    return {"decision": "deny", "reason": "\n".join(lines)}


def main() -> int:
    try:
        raw = sys.stdin.read()
        payload = json.loads(raw) if raw.strip() else {}
        result = handle_pre_tool_use(payload)
    except Exception:
        result = {"decision": "allow"}

    sys.stdout.write(json.dumps(result, ensure_ascii=False) + "\n")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
