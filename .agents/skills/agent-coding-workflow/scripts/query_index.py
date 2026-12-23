#!/usr/bin/env python3
"""Fast CLI for AI agents to query CiteLens docs/code-map/INDEX.json and blast radius."""

from __future__ import annotations

import argparse
from collections import deque
import json
from pathlib import Path
import sys
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

import index_codebase  # noqa: E402
import validate_code_rules as vcr  # noqa: E402


def load_index(repo_root: Path) -> dict[str, Any]:
    index_path = repo_root / "docs" / "code-map" / "INDEX.json"
    if not index_path.is_file():
        return index_codebase.build_index(repo_root)
    return json.loads(index_path.read_text(encoding="utf-8"))


def resolve_target_id(data: dict[str, Any], target: str) -> str | None:
    nodes = data["nodes"]
    if target in nodes:
        return target
    norm = vcr.normalize_rel_path(target)
    for cid, node in nodes.items():
        if node["file"] == norm or node["doc"] == norm or node["file"].endswith(norm):
            return cid
    return None


def compute_impact(data: dict[str, Any], root_id: str) -> dict[str, Any]:
    nodes = data["nodes"]
    visited: dict[str, int] = {root_id: 0}
    queue: deque[tuple[str, int]] = deque([(root_id, 0)])
    details: list[dict[str, Any]] = []
    tests: set[str] = set(nodes[root_id].get("tests", []))

    while queue:
        curr_id, depth = queue.popleft()
        curr = nodes[curr_id]

        # Direct reverse callers
        for caller_id in curr.get("used_by", []):
            if caller_id in nodes and caller_id not in visited:
                visited[caller_id] = depth + 1
                queue.append((caller_id, depth + 1))
                details.append(
                    {
                        "id": caller_id,
                        "depth": depth + 1,
                        "via": curr_id,
                        "relation": "used_by",
                        "file": nodes[caller_id]["file"],
                        "doc": nodes[caller_id]["doc"],
                    }
                )
                tests.update(nodes[caller_id].get("tests", []))

        # Cross-stack links (shared endpoint / db table)
        for link in curr.get("cross_stack_links", []):
            peer_id = link["id"]
            if peer_id in nodes and peer_id not in visited:
                visited[peer_id] = depth + 1
                queue.append((peer_id, depth + 1))
                details.append(
                    {
                        "id": peer_id,
                        "depth": depth + 1,
                        "via": curr_id,
                        "relation": f"{link['reason']}:{link['detail']}",
                        "file": nodes[peer_id]["file"],
                        "doc": nodes[peer_id]["doc"],
                    }
                )
                tests.update(nodes[peer_id].get("tests", []))

    details.sort(key=lambda d: (d["depth"], d["id"]))
    return {
        "root": root_id,
        "root_file": nodes[root_id]["file"],
        "root_doc": nodes[root_id]["doc"],
        "impacted": details,
        "impacted_count": len(details),
        "affected_docs": sorted({nodes[root_id]["doc"]} | {d["doc"] for d in details}),
        "affected_tests": sorted(tests),
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Query CiteLens code-map INDEX.json mechanically.")
    parser.add_argument("--repo-root", default=None, help="프로젝트 루트 경로 (생략 시 자동 계산)")
    parser.add_argument("--json", action="store_true", help="JSON 형식으로 출력")
    group = parser.add_mutually_exclusive_group(required=True)
    group.add_argument("--id", help="특정 Component ID 상세 조회")
    group.add_argument("--req", help="요구사항(FR-xxx / NFR-xx) 매핑 컴포넌트 조회")
    group.add_argument("--feature", help="Feature(Bounded Context)별 컴포넌트 조회")
    group.add_argument("--impact", help="Component ID 또는 파일 경로의 전이 영향 범위(Blast Radius) 조회")
    group.add_argument("--check-drift", action="store_true", help="인덱스 및 문서 드리프트 검사")
    args = parser.parse_args()

    repo_root = (
        Path(args.repo_root).resolve()
        if args.repo_root
        else Path(__file__).resolve().parents[4]
    )

    if args.check_drift:
        drifts = index_codebase.find_drifts(repo_root)
        if args.json:
            print(json.dumps({"ok": not drifts, "drifts": drifts}, ensure_ascii=False, indent=2))
        elif drifts:
            print(f"[DRIFT] {len(drifts)}개 파일이 최신 코드와 불일치합니다:")
            for d in drifts:
                print(f"  - {d}")
        else:
            print("[OK] 드리프트 없음")
        return 1 if drifts else 0

    data = load_index(repo_root)
    nodes = data["nodes"]

    if args.id:
        node = nodes.get(args.id)
        if not node:
            print(f"[NOT FOUND] Component ID '{args.id}'가 인덱스에 없습니다.", file=sys.stderr)
            return 1
        if args.json:
            print(json.dumps(node, ensure_ascii=False, indent=2))
        else:
            print(f"Component: {node['id']} ({node['feature']}/{node['layer']})")
            print(f"  file: {node['file']} ({node['line_count']} lines)")
            print(f"  doc : {node['doc']}")
            print(f"  role: {node['role']}")
            print(f"  reqs: {', '.join(node['reqs'])}")
            print(f"  depends_on: {', '.join(node['depends_on']) or 'none'}")
            print(f"  used_by   : {', '.join(node['used_by']) or 'none'}")
            if node["cross_stack_links"]:
                links = ", ".join(f"{l['id']} ({l['reason']}:{l['detail']})" for l in node["cross_stack_links"])
                print(f"  cross_stack: {links}")
            print(f"  tests     : {', '.join(node['tests']) or 'none'}")
        return 0

    if args.req:
        cids = data.get("by_requirement", {}).get(args.req, [])
        items = [nodes[cid] for cid in cids if cid in nodes]
        if args.json:
            print(json.dumps({"requirement": args.req, "components": items}, ensure_ascii=False, indent=2))
        else:
            print(f"Requirement {args.req}: {len(items)} component(s)")
            for n in items:
                print(f"  - {n['id']} | {n['file']} | doc: {n['doc']}")
        return 0

    if args.feature:
        cids = data.get("by_feature", {}).get(args.feature, [])
        grouped: dict[str, list[dict[str, Any]]] = {}
        for cid in cids:
            n = nodes[cid]
            grouped.setdefault(n["layer"], []).append(n)
        if args.json:
            print(json.dumps({"feature": args.feature, "layers": grouped}, ensure_ascii=False, indent=2))
        else:
            print(f"Feature '{args.feature}': {len(cids)} component(s)")
            for layer, items in sorted(grouped.items()):
                print(f"  [{layer}]")
                for n in items:
                    print(f"    - {n['id']} | {n['file']} | {n['role']}")
        return 0

    if args.impact:
        root_id = resolve_target_id(data, args.impact)
        if not root_id:
            print(f"[NOT FOUND] 대상 '{args.impact}'을(를) 인덱스에서 찾을 수 없습니다.", file=sys.stderr)
            return 1
        impact = compute_impact(data, root_id)
        if args.json:
            print(json.dumps(impact, ensure_ascii=False, indent=2))
        else:
            print(f"Blast Radius for {impact['root']} ({impact['root_file']})")
            print(f"  Root doc: {impact['root_doc']}")
            print(f"  Impacted components ({impact['impacted_count']}):")
            for d in impact["impacted"]:
                print(f"    - [depth {d['depth']}] {d['id']} via {d['via']} ({d['relation']}) -> {d['doc']}")
            print(f"  Affected tests ({len(impact['affected_tests'])}):")
            for t in impact["affected_tests"]:
                print(f"    - {t}")
        return 0

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
