#!/usr/bin/env python3
"""Export Antigravity conversation raw Q&A transcript and brain artifacts into the CiteLens repo.

- Raw Q&A markdown -> docs/chat-raw/<slug>-raw.md (gitignored, local-only backup)
- Brain artifacts (implementation_plan.md, walkthrough.md, task.md) -> docs/artifacts/<slug>/ (optional)
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
import os
from pathlib import Path
import re
import sys
from typing import Iterable

ARTIFACT_CANDIDATES = ("implementation_plan.md", "walkthrough.md", "task.md")

SECRET_PATTERNS: list[tuple[re.Pattern[str], str]] = [
    (re.compile(r"\bsk-[A-Za-z0-9_-]{20,}\b"), "sk-[REDACTED]"),
    (re.compile(r"\bAIza[0-9A-Za-z_-]{35}\b"), "AIza[REDACTED]"),
    (re.compile(r"\bgh[pousr]_[A-Za-z0-9]{25,}\b"), "gh_[REDACTED]"),
    (re.compile(r"(?i)(Bearer\s+)[A-Za-z0-9._\-]{20,}"), r"\1[REDACTED]"),
    (
        re.compile(
            r"(?i)\b([A-Z0-9_]*(?:API_KEY|SECRET|TOKEN|PASSWORD|PASSWD|PRIVATE_KEY))\s*([:=])\s*(['\"]?)([^\s'\"]{8,})\3"
        ),
        r"\1\2\3[REDACTED]\3",
    ),
]

USER_REQUEST_RE = re.compile(r"<USER_REQUEST>\s*(.*?)\s*</USER_REQUEST>", re.DOTALL)


def redact_secrets(text: str) -> str:
    masked = text
    for pattern, replacement in SECRET_PATTERNS:
        masked = pattern.sub(replacement, masked)
    return masked


def candidate_brain_roots() -> list[Path]:
    home = Path.home()
    roots = [
        home / ".gemini" / "antigravity" / "brain",
        home / ".gemini" / "antigravity-cli" / "brain",
    ]
    return [r for r in roots if r.is_dir()]


def resolve_brain_dir(conv_id: str | None) -> Path:
    roots = candidate_brain_roots()
    if not roots:
        raise FileNotFoundError("Antigravity brain 디렉터리를 찾을 수 없습니다 (~/.gemini/antigravity/brain).")

    if conv_id:
        for root in roots:
            target = root / conv_id
            if target.is_dir():
                return target
        raise FileNotFoundError(f"대화 ID '{conv_id}' 디렉터리를 찾을 수 없습니다.")

    candidates: list[tuple[float, Path]] = []
    for root in roots:
        for child in root.iterdir():
            log_file = child / ".system_generated" / "logs" / "transcript_full.jsonl"
            fallback_file = child / ".system_generated" / "logs" / "transcript.jsonl"
            target_log = log_file if log_file.is_file() else fallback_file
            if child.is_dir() and target_log.is_file():
                candidates.append((target_log.stat().st_mtime, child))

    if not candidates:
        raise FileNotFoundError("로그가 존재하는 최근 Antigravity 세션을 찾을 수 없습니다.")
    candidates.sort(key=lambda item: item[0], reverse=True)
    return candidates[0][1]


def extract_user_text(raw_content: str) -> str:
    match = USER_REQUEST_RE.search(raw_content)
    if match:
        return match.group(1).strip()
    return raw_content.strip()


def iter_jsonl(path: Path) -> Iterable[dict]:
    with path.open("r", encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line:
                continue
            try:
                yield json.loads(line)
            except json.JSONDecodeError:
                continue


def render_raw_markdown(
    conv_id: str,
    entries: list[dict],
    include_tools: bool,
) -> str:
    exported_at = dt.datetime.now().astimezone().isoformat(timespec="seconds")
    total_in = sum(int(e.get("input_tokens", 0) or 0) for e in entries)
    total_out = sum(int(e.get("output_tokens", 0) or 0) for e in entries)
    models = sorted({str(e["model"]) for e in entries if e.get("model")})

    out: list[str] = [
        f"# Raw Chat Transcript — `{conv_id}`",
        "",
        f"- **Exported At:** `{exported_at}`",
        f"- **Conversation ID:** `{conv_id}`",
        f"- **Models Used:** `{', '.join(models) if models else 'N/A'}`",
        f"- **Accumulated Tokens (Input / Output):** `{total_in:,}` / `{total_out:,}`",
        "- **Security Note:** 민감 패턴 자동 마스킹 적용됨 (`docs/chat-raw/`는 `.gitignore` 처리되어 로컬에만 보관)",
        "",
        "---",
        "",
    ]

    turn_no = 0
    for entry in entries:
        source = entry.get("source", "")
        etype = entry.get("type", "")
        created_at = entry.get("created_at", "")
        content = entry.get("content") or ""
        tool_calls = entry.get("tool_calls") or []

        if source == "USER_EXPLICIT" and etype == "USER_INPUT":
            turn_no += 1
            user_text = redact_secrets(extract_user_text(content))
            out.append(f"## [Turn {turn_no}] User ({created_at})")
            out.append("")
            out.append(user_text)
            out.append("")
        elif source == "MODEL" and etype == "PLANNER_RESPONSE":
            if include_tools and tool_calls:
                names = ", ".join(f"`{tc.get('name', 'unknown')}`" for tc in tool_calls)
                out.append(f"- *Tool Calls ({created_at}):* {names}")
                out.append("")
            if content.strip():
                out.append(f"### Assistant ({created_at})")
                out.append("")
                out.append(redact_secrets(content.strip()))
                out.append("")
        elif include_tools and "exit_code" in entry:
            exit_code = entry.get("exit_code")
            out.append(f"- *Command Result (`exit_code={exit_code}` at {created_at})*")
            out.append("")

    return "\n".join(out).rstrip() + "\n"


def copy_brain_artifacts(brain_dir: Path, dest_dir: Path) -> list[Path]:
    copied: list[Path] = []
    for filename in ARTIFACT_CANDIDATES:
        src = brain_dir / filename
        if src.is_file():
            dest_dir.mkdir(parents=True, exist_ok=True)
            dst = dest_dir / filename
            dst.write_text(redact_secrets(src.read_text(encoding="utf-8")), encoding="utf-8")
            copied.append(dst)
    return copied


def main() -> int:
    parser = argparse.ArgumentParser(description="Export Antigravity raw chat & brain artifacts.")
    parser.add_argument("--conv-id", help="Antigravity Conversation ID (생략 시 최신 세션 자동 선택)")
    parser.add_argument("--slug", required=True, help="저장 파일 접두어 (예: 2026-12-21-01-logging-setup)")
    parser.add_argument("--repo-root", default=".", help="프로젝트 루트 경로 (기본값: 현재 디렉터리)")
    parser.add_argument("--include-tools", action="store_true", help="도구 호출 및 명령어 종료 코드 요약 포함")
    parser.add_argument("--copy-artifacts", action="store_true", help="brain 내 Planning/Walkthrough 아티팩트 복사")
    args = parser.parse_args()

    repo_root = Path(args.repo_root).resolve()
    brain_dir = resolve_brain_dir(args.conv_id)
    conv_id = brain_dir.name

    logs_dir = brain_dir / ".system_generated" / "logs"
    log_path = logs_dir / "transcript_full.jsonl"
    if not log_path.is_file():
        log_path = logs_dir / "transcript.jsonl"
    if not log_path.is_file():
        print(f"[ERROR] 트랜스크립트 파일을 찾을 수 없습니다: {logs_dir}", file=sys.stderr)
        return 1

    entries = list(iter_jsonl(log_path))
    raw_dir = repo_root / "docs" / "chat-raw"
    raw_dir.mkdir(parents=True, exist_ok=True)
    raw_out_path = raw_dir / f"{args.slug}-raw.md"
    raw_out_path.write_text(
        render_raw_markdown(conv_id=conv_id, entries=entries, include_tools=args.include_tools),
        encoding="utf-8",
    )
    print(f"[OK] Raw chat exported: {raw_out_path.relative_to(repo_root)}")

    if args.copy_artifacts:
        artifact_dest = repo_root / "docs" / "artifacts" / args.slug
        copied = copy_brain_artifacts(brain_dir=brain_dir, dest_dir=artifact_dest)
        if copied:
            for c in copied:
                print(f"[OK] Artifact copied: {c.relative_to(repo_root)}")
        else:
            print("[INFO] 현재 세션에 복사할 Planning 아티팩트(implementation_plan/walkthrough/task.md)가 없습니다.")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
