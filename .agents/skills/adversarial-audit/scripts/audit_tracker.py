#!/usr/bin/env python3
"""CiteLens Periodic Adversarial (Assume-Broken) Audit Tracker.

Tracks changed commits, production files, line churn, and high-risk surfaces since
`docs/audits/AUDIT_LEDGER.json`'s `last_audited_commit`, validates ledger/report
integrity, prints 100% diff scopes mapped to 7 adversarial attack axes, and records
completed audits.
"""

from __future__ import annotations

import argparse
import datetime as dt
import json
from pathlib import Path
import re
import subprocess
import sys
from typing import Any

LEDGER_REL = "docs/audits/AUDIT_LEDGER.json"
AUDITS_DIR_REL = "docs/audits"

DEFAULT_THRESHOLDS: dict[str, int] = {
    "max_prod_commits": 3,
    "max_prod_files": 6,
    "max_prod_lines": 250,
    "max_high_risk_files": 1,
}

REQUIRED_LEDGER_KEYS = (
    "schema_version",
    "last_audited_commit",
    "last_audited_at",
    "last_audit_report",
    "thresholds",
    "history",
)

REQUIRED_REPORT_MARKERS = (
    "## 1. 감사 범위",
    "## 2. 전면 불신 공격 매트릭스",
    "## 4. 독립 실행 증거",
    "## 5. 최종 판정",
)

AUDIT_METADATA_PREFIXES = (
    "docs/audits/",
    "docs/devlog/",
    "docs/chat-raw/",
)

AUDIT_METADATA_EXACT = {
    "WORK_DASHBOARD.md",
    "docs/code-map/INDEX.json",
    "docs/code-map/INDEX.md",
    "docs/code-map/DEPENDENCY_GRAPH.md",
}

TS_EXEMPT_SUFFIXES = (".test.ts", ".test.tsx", ".spec.ts", ".spec.tsx", ".d.ts")

HIGH_RISK_BASENAME_RE = re.compile(
    r"(?i)(lock|cache|outbox|budget|ratelimit|transaction|security|auth|dryrun|lease|retry|dlq)"
)


def normalize_rel_path(rel_path: str) -> str:
    cleaned = rel_path.replace("\\", "/")
    while cleaned.startswith("./"):
        cleaned = cleaned[2:]
    return cleaned.lstrip("/")


def is_audit_metadata_only(rel_path: str) -> bool:
    rel = normalize_rel_path(rel_path)
    if rel in AUDIT_METADATA_EXACT:
        return True
    return any(rel.startswith(prefix) for prefix in AUDIT_METADATA_PREFIXES)


def is_production_code(rel_path: str) -> bool:
    rel = normalize_rel_path(rel_path)
    if rel.startswith("backend/src/main/java/") and rel.endswith(".java"):
        return True
    if rel.startswith("backend/src/main/resources/db/migration/"):
        return True
    if rel.startswith("frontend/src/") and (rel.endswith(".ts") or rel.endswith(".tsx")):
        return not any(rel.endswith(suf) for suf in TS_EXEMPT_SUFFIXES)
    if rel.startswith("scripts/") and (rel.endswith(".py") or rel.endswith(".sh")):
        return True
    return False


def is_test_file(rel_path: str) -> bool:
    rel = normalize_rel_path(rel_path)
    if rel.startswith("backend/src/test/"):
        return True
    if rel.startswith("frontend/src/") and any(rel.endswith(suf) for suf in (".test.ts", ".test.tsx", ".spec.ts", ".spec.tsx")):
        return True
    if rel.startswith("scripts/") and "test" in Path(rel).name.lower():
        return True
    return False


def is_high_risk_file(rel_path: str) -> bool:
    rel = normalize_rel_path(rel_path)
    name = Path(rel).name
    if rel.startswith("backend/src/main/resources/db/migration/") and (name.endswith(".sql") or name.endswith(".conf")):
        return True
    if rel == "docs/api/openapi.yaml":
        return True
    if rel.startswith("backend/src/main/resources/application") and (name.endswith(".yml") or name.endswith(".yaml")):
        return True
    if re.match(r"^docker-compose.*\.ya?ml$", name):
        return True
    if rel.startswith(".agents/rules/") and name.endswith(".md"):
        return True
    if rel.startswith(".agents/skills/") and "/scripts/" in rel and name.endswith(".py"):
        return True
    if rel.startswith(".githooks/") or rel.startswith(".github/workflows/"):
        return True
    if is_production_code(rel) and HIGH_RISK_BASENAME_RE.search(name):
        return True
    return False


def suggest_attack_axes(rel_path: str) -> list[str]:
    rel = normalize_rel_path(rel_path)
    lower = rel.lower()
    axes: list[str] = []
    if is_test_file(rel):
        axes.extend(["축6(테스트 자체)", "축3(폴백 실실행)"])
        return axes
    if "/db/migration/" in lower or "jdbc" in lower or "repository" in lower or "dryrun" in lower or lower.endswith(".sql"):
        axes.append("축1(DB/Tx/SQL)")
    if re.search(r"(lock|cache|outbox|budget|ratelimit|lease|retry|dlq|redis|async|scheduler|worker)", lower):
        axes.append("축2(분산/동시성)")
    if re.search(r"(adapter|handler|client|fallback|retry|budget|lock|cache|dryrun|hook)", lower):
        axes.append("축3(장애/폴백)")
    if "openapi.yaml" in lower or "/adapter/in/" in lower or rel.startswith("frontend/src/"):
        axes.append("축4(계약/UI)")
    if rel.startswith(".agents/") or rel.startswith(".githooks/") or rel.startswith(".github/") or rel.endswith(".md"):
        axes.append("축5(아키텍처/ADR/거버넌스)")
    if not axes:
        axes.append("축5(아키텍처/문서)")
    axes.append("축7(보안/위생)")
    return list(dict.fromkeys(axes))


def _run_git(repo_root: Path, args: list[str]) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        ["git", *args],
        cwd=repo_root,
        text=True,
        capture_output=True,
        check=False,
    )


def _commit_exists(repo_root: Path, commit_ref: str) -> bool:
    if not commit_ref:
        return False
    res = _run_git(repo_root, ["cat-file", "-e", f"{commit_ref}^{{commit}}"])
    return res.returncode == 0


def _resolve_commit(repo_root: Path, commit_ref: str) -> str | None:
    res = _run_git(repo_root, ["rev-parse", "--verify", f"{commit_ref}^{{commit}}"])
    if res.returncode != 0:
        return None
    return res.stdout.strip()


def _count_file_lines(abs_path: Path) -> int:
    try:
        raw = abs_path.read_bytes()
    except OSError:
        return 0
    if b"\x00" in raw:
        return 0
    text = raw.decode("utf-8", errors="replace")
    return len(text.splitlines())


def _load_ledger_raw(repo_root: Path) -> tuple[dict[str, Any] | None, list[str]]:
    ledger_path = repo_root / LEDGER_REL
    if not ledger_path.is_file():
        return None, [f"감사 원장이 없습니다: '{LEDGER_REL}'"]
    try:
        data = json.loads(ledger_path.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as exc:
        return None, [f"감사 원장 JSON 파싱 실패('{LEDGER_REL}'): {exc}"]
    if not isinstance(data, dict):
        return None, [f"감사 원장 루트는 JSON 객체여야 합니다: '{LEDGER_REL}'"]
    return data, []


def _validate_report_file(repo_root: Path, report_rel: str, label: str) -> list[str]:
    errors: list[str] = []
    norm = normalize_rel_path(report_rel)
    if not norm.startswith(AUDITS_DIR_REL + "/"):
        errors.append(f"{label} 경로는 '{AUDITS_DIR_REL}/' 하위여야 합니다: '{norm}'")
        return errors
    audits_root = (repo_root / AUDITS_DIR_REL).resolve()
    report_path = (repo_root / norm).resolve()
    try:
        report_path.relative_to(audits_root)
    except ValueError:
        errors.append(f"{label} 경로가 '{AUDITS_DIR_REL}/' 디렉터리를 벗어납니다: '{norm}'")
        return errors
    if not report_path.is_file():
        errors.append(f"{label} 리포트 파일이 존재하지 않습니다: '{norm}'")
        return errors
    try:
        content = report_path.read_text(encoding="utf-8")
    except OSError as exc:
        errors.append(f"{label} 리포트 읽기 실패('{norm}'): {exc}")
        return errors
    missing = [marker for marker in REQUIRED_REPORT_MARKERS if marker not in content]
    if missing:
        errors.append(f"{label}('{norm}') 필수 섹션 누락: {', '.join(missing)}")
    return errors


def validate_ledger(repo_root: Path) -> list[str]:
    data, load_errors = _load_ledger_raw(repo_root)
    if load_errors or data is None:
        return load_errors

    errors: list[str] = []
    missing_keys = [key for key in REQUIRED_LEDGER_KEYS if key not in data]
    if missing_keys:
        errors.append(f"감사 원장 필수 키 누락: {', '.join(missing_keys)}")
        return errors

    last_commit = str(data.get("last_audited_commit") or "").strip()
    if not last_commit or not _commit_exists(repo_root, last_commit):
        errors.append(f"유효하지 않은 last_audited_commit: '{last_commit}'")

    history = data.get("history")
    if not isinstance(history, list):
        errors.append("감사 원장 'history'는 배열이어야 합니다.")
        history = []

    last_report = data.get("last_audit_report")
    if last_report is None:
        if len(history) > 0:
            errors.append("history가 비어 있지 않으므로 last_audit_report는 null일 수 없습니다.")
    elif not isinstance(last_report, str) or not last_report.strip():
        errors.append("last_audit_report는 유효한 문자열 경로 또는 null이어야 합니다.")
    else:
        errors.extend(_validate_report_file(repo_root, last_report, "last_audit_report"))

    for idx, entry in enumerate(history):
        label = f"history[{idx}]"
        if not isinstance(entry, dict):
            errors.append(f"{label}은 JSON 객체여야 합니다.")
            continue
        rep = entry.get("report")
        if not isinstance(rep, str) or not rep.strip():
            errors.append(f"{label}.report가 비어 있습니다.")
        else:
            errors.extend(_validate_report_file(repo_root, rep, f"{label}.report"))
        entry_commit = str(entry.get("commit") or "").strip()
        if entry_commit and not _commit_exists(repo_root, entry_commit):
            errors.append(f"{label}.commit이 유효하지 않습니다: '{entry_commit}'")

    return errors


def _parse_thresholds(data: dict[str, Any] | None) -> dict[str, int]:
    merged = dict(DEFAULT_THRESHOLDS)
    raw = (data or {}).get("thresholds")
    if isinstance(raw, dict):
        for key in DEFAULT_THRESHOLDS:
            if key in raw:
                try:
                    merged[key] = max(1, int(raw[key]))
                except (TypeError, ValueError):
                    pass
    return merged


def _parse_numstat(output: str) -> dict[str, tuple[int, int]]:
    stats: dict[str, tuple[int, int]] = {}
    for line in output.splitlines():
        parts = line.split("\t")
        if len(parts) < 3:
            continue
        add_s, del_s, path_raw = parts[0], parts[1], parts[-1]
        if "=>" in path_raw:
            path_raw = path_raw.split("=>")[-1].strip().strip("}")
        rel = normalize_rel_path(path_raw.strip())
        added = int(add_s) if add_s.isdigit() else 0
        deleted = int(del_s) if del_s.isdigit() else 0
        prev_a, prev_d = stats.get(rel, (0, 0))
        stats[rel] = (prev_a + added, prev_d + deleted)
    return stats


def evaluate_audit_status(repo_root: Path, base_override: str | None = None) -> dict[str, Any]:
    repo_root = repo_root.resolve()
    ledger, load_errors = _load_ledger_raw(repo_root)
    ledger_errors = load_errors if load_errors else validate_ledger(repo_root)
    thresholds = _parse_thresholds(ledger)

    head_commit = _resolve_commit(repo_root, "HEAD") or ""
    base_commit = (
        _resolve_commit(repo_root, base_override)
        if base_override
        else str((ledger or {}).get("last_audited_commit") or "").strip()
    )
    if not base_commit or not _commit_exists(repo_root, base_commit):
        return {
            "ok": False,
            "ledger_errors": ledger_errors or [f"유효한 기준 커밋을 찾을 수 없습니다: '{base_commit}'"],
            "audit_due": False,
            "due_reasons": [],
            "last_audited_commit": base_commit or "",
            "head_commit": head_commit,
            "counts": {"prod_commits": 0, "prod_files": 0, "prod_lines": 0, "high_risk_files": 0},
            "thresholds": thresholds,
            "files": {"high_risk": [], "production": [], "tests": [], "docs_config": []},
            "file_stats": {},
        }

    # 1. Committed history since base_commit
    log_res = _run_git(repo_root, ["log", "--name-only", "--pretty=format:__COMMIT__:%H", f"{base_commit}..HEAD"])
    prod_commits_set: set[str] = set()
    committed_files: set[str] = set()
    current_commit = ""
    for line in log_res.stdout.splitlines():
        s = line.strip()
        if not s:
            continue
        if s.startswith("__COMMIT__:"):
            current_commit = s.split(":", 1)[1].strip()
            continue
        rel = normalize_rel_path(s)
        committed_files.add(rel)
        if current_commit and not is_audit_metadata_only(rel) and (is_production_code(rel) or is_high_risk_file(rel)):
            prod_commits_set.add(current_commit)

    # 2. Net line churn vs base_commit (covers committed + staged + unstaged without double-counting)
    numstat_res = _run_git(repo_root, ["diff", "--numstat", base_commit])
    file_stats = _parse_numstat(numstat_res.stdout)

    # 3. Working-tree tracked changes (vs HEAD) + untracked non-ignored files
    wt_res = _run_git(repo_root, ["diff", "--name-only", "HEAD"])
    wt_files = {normalize_rel_path(line.strip()) for line in wt_res.stdout.splitlines() if line.strip()}
    untracked_res = _run_git(repo_root, ["ls-files", "--others", "--exclude-standard"])
    untracked_files = {normalize_rel_path(line.strip()) for line in untracked_res.stdout.splitlines() if line.strip()}
    for rel in untracked_files:
        file_stats[rel] = (_count_file_lines(repo_root / rel), 0)

    all_changed = sorted((committed_files | wt_files | untracked_files | set(file_stats.keys())))

    high_risk: list[str] = []
    production: list[str] = []
    tests: list[str] = []
    docs_config: list[str] = []
    counted_prod_files: set[str] = set()
    counted_hr_files: set[str] = set()
    prod_lines = 0

    for rel in all_changed:
        if is_audit_metadata_only(rel):
            continue
        add_n, del_n = file_stats.get(rel, (0, 0))
        hr = is_high_risk_file(rel)
        prod = is_production_code(rel)
        if hr:
            high_risk.append(rel)
            counted_hr_files.add(rel)
        if prod:
            if not hr:
                production.append(rel)
            counted_prod_files.add(rel)
        elif not hr:
            if is_test_file(rel):
                tests.append(rel)
            else:
                docs_config.append(rel)
        if prod or (hr and not rel.endswith(".md")):
            prod_lines += add_n + del_n

    counts = {
        "prod_commits": len(prod_commits_set),
        "prod_files": len(counted_prod_files),
        "prod_lines": prod_lines,
        "high_risk_files": len(counted_hr_files),
    }

    due_reasons: list[str] = []
    if counts["high_risk_files"] >= thresholds["max_high_risk_files"]:
        due_reasons.append(f"high_risk_files {counts['high_risk_files']} >= {thresholds['max_high_risk_files']}")
    if counts["prod_commits"] >= thresholds["max_prod_commits"]:
        due_reasons.append(f"prod_commits {counts['prod_commits']} >= {thresholds['max_prod_commits']}")
    if counts["prod_files"] >= thresholds["max_prod_files"]:
        due_reasons.append(f"prod_files {counts['prod_files']} >= {thresholds['max_prod_files']}")
    if counts["prod_lines"] >= thresholds["max_prod_lines"]:
        due_reasons.append(f"prod_lines {counts['prod_lines']} >= {thresholds['max_prod_lines']}")

    return {
        "ok": len(ledger_errors) == 0,
        "ledger_errors": ledger_errors,
        "audit_due": bool(due_reasons),
        "due_reasons": due_reasons,
        "last_audited_commit": base_commit,
        "head_commit": head_commit,
        "counts": counts,
        "thresholds": thresholds,
        "files": {
            "high_risk": high_risk,
            "production": production,
            "tests": tests,
            "docs_config": docs_config,
        },
        "file_stats": {rel: {"added": a, "deleted": d} for rel, (a, d) in sorted(file_stats.items()) if not is_audit_metadata_only(rel)},
    }


def cmd_check(args: argparse.Namespace, repo_root: Path) -> int:
    status = evaluate_audit_status(repo_root)
    if args.json:
        print(json.dumps(status, ensure_ascii=False, indent=2))
    if args.validate_ledger and status["ledger_errors"]:
        if not args.json:
            print("[FAIL] AUDIT_LEDGER 검증 실패:")
            for err in status["ledger_errors"]:
                print(f"  - {err}")
        return 1

    c = status["counts"]
    t = status["thresholds"]
    base_short = status["last_audited_commit"][:7]
    if status["audit_due"]:
        if not args.json:
            print(
                f"[AUDIT DUE] 주기적 적대적 감사 필요 (기준 {base_short} | "
                f"커밋 {c['prod_commits']}/{t['max_prod_commits']}, "
                f"파일 {c['prod_files']}/{t['max_prod_files']}, "
                f"줄 {c['prod_lines']}/{t['max_prod_lines']}, "
                f"고위험 {c['high_risk_files']}/{t['max_high_risk_files']})"
            )
            print(f"  사유: {', '.join(status['due_reasons'])}")
        return 2 if args.strict_due else 0

    if not args.json:
        print(
            f"[OK] 주기적 적대적 감사 상태 정상 (기준 {base_short} | "
            f"커밋 {c['prod_commits']}/{t['max_prod_commits']}, "
            f"파일 {c['prod_files']}/{t['max_prod_files']}, "
            f"줄 {c['prod_lines']}/{t['max_prod_lines']}, "
            f"고위험 {c['high_risk_files']}/{t['max_high_risk_files']})"
        )
    return 0


def cmd_scope(args: argparse.Namespace, repo_root: Path) -> int:
    status = evaluate_audit_status(repo_root, base_override=args.base)
    if status["ledger_errors"] and not args.base:
        print("[FAIL] AUDIT_LEDGER 오류:")
        for err in status["ledger_errors"]:
            print(f"  - {err}")
        return 1

    print(f"# Adversarial Audit Scope (100% Diff Coverage)")
    print(f"- Base Commit: `{status['last_audited_commit']}`")
    print(f"- Head Commit: `{status['head_commit']}`")
    print(f"- Audit Due: `{status['audit_due']}` ({', '.join(status['due_reasons']) or 'below threshold'})")
    print()

    sections = (
        ("High-Risk", status["files"]["high_risk"]),
        ("Production", status["files"]["production"]),
        ("Tests", status["files"]["tests"]),
        ("Docs / Config", status["files"]["docs_config"]),
    )
    for title, items in sections:
        print(f"## {title} ({len(items)})")
        if not items:
            print("- (none)")
        else:
            for rel in items:
                st = status["file_stats"].get(rel, {"added": 0, "deleted": 0})
                axes = ", ".join(suggest_attack_axes(rel))
                print(f"- `{rel}` (`+{st['added']}/-{st['deleted']}`) — {axes}")
        print()
    return 0


def cmd_record(args: argparse.Namespace, repo_root: Path) -> int:
    data, load_errors = _load_ledger_raw(repo_root)
    if load_errors or data is None:
        print("[FAIL] " + "; ".join(load_errors))
        return 1

    report_rel = normalize_rel_path(args.report)
    report_errors = _validate_report_file(repo_root, report_rel, "report")
    if report_errors:
        print("[FAIL] " + "; ".join(report_errors))
        return 1

    commit_sha = _resolve_commit(repo_root, args.commit)
    if not commit_sha:
        print(f"[FAIL] 유효하지 않은 커밋 참조입니다: '{args.commit}'")
        return 1

    found = int(args.findings_found)
    fixed = int(args.findings_fixed)
    if found < 0 or fixed < 0 or fixed > found:
        print("[FAIL] findings-found / findings-fixed 수치가 유효하지 않습니다 (0 <= fixed <= found).")
        return 1
    if found > fixed and not args.allow_open:
        print(f"[FAIL] 미해결 결함이 남아 있습니다 ({found - fixed}건). 모두 수정·재검증 후 기록하세요.")
        return 1

    now_iso = dt.datetime.now(dt.timezone(dt.timedelta(hours=9))).isoformat(timespec="seconds")
    entry = {
        "audited_at": now_iso,
        "base_commit": data.get("last_audited_commit"),
        "commit": commit_sha,
        "report": report_rel,
        "findings_found": found,
        "findings_fixed": fixed,
        "summary": args.summary.strip(),
    }
    history = data.setdefault("history", [])
    if not isinstance(history, list):
        history = []
        data["history"] = history
    history.append(entry)
    data["last_audited_commit"] = commit_sha
    data["last_audited_at"] = now_iso
    data["last_audit_report"] = report_rel

    ledger_path = repo_root / LEDGER_REL
    ledger_path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"[OK] 감사 원장 갱신 완료: {LEDGER_REL} (commit={commit_sha[:7]}, report={report_rel})")
    return 0


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description="CiteLens periodic adversarial audit tracker.")
    parser.add_argument("--repo-root", default=None, help="저장소 루트 경로 (생략 시 자동 탐색)")
    sub = parser.add_subparsers(dest="command", required=True)

    p_check = sub.add_parser("check", help="감사 원장 무결성 및 주기적 감사 도래 여부 확인")
    p_check.add_argument("--validate-ledger", action="store_true")
    p_check.add_argument("--strict-due", action="store_true")
    p_check.add_argument("--json", action="store_true")

    p_scope = sub.add_parser("scope", help="직전 감사 커밋 이후 100% 변동 범위 및 공격 축 출력")
    p_scope.add_argument("--base", default=None)

    p_rec = sub.add_parser("record", help="완료된 적대적 감사 리포트를 AUDIT_LEDGER.json에 기록")
    p_rec.add_argument("--report", required=True)
    p_rec.add_argument("--findings-found", required=True, type=int)
    p_rec.add_argument("--findings-fixed", required=True, type=int)
    p_rec.add_argument("--summary", required=True)
    p_rec.add_argument("--commit", default="HEAD")
    p_rec.add_argument("--allow-open", action="store_true")
    return parser


def main() -> int:
    parser = build_parser()
    args = parser.parse_args()
    repo_root = (
        Path(args.repo_root).resolve()
        if args.repo_root
        else Path(__file__).resolve().parents[4]
    )
    if args.command == "check":
        return cmd_check(args, repo_root)
    if args.command == "scope":
        return cmd_scope(args, repo_root)
    if args.command == "record":
        return cmd_record(args, repo_root)
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
