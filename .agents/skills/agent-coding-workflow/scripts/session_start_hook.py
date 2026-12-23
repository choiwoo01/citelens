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

    return (
        "[CiteLens Agent-First Governance Active]\n"
        f"- 현재 코드 맵 현황: 컴포넌트 {comp_count}개 / Feature {feat_count}개 / 의존 엣지 {edge_count}개 (`docs/code-map/INDEX.json`).\n"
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
