#!/usr/bin/env python3
"""CiteLens bidirectional code indexer & auto-documentation generator.

Scans production code (Java, TS/TSX, SQL migrations) and test files to build:
- docs/code-map/INDEX.json (machine-readable graph + inverted indexes)
- docs/code-map/INDEX.md (catalog + FR/NFR traceability matrix)
- docs/code-map/DEPENDENCY_GRAPH.md (Mermaid diagrams + High Fan-In table)
- <!-- AUTO-INDEX:START --> ... <!-- AUTO-INDEX:END --> inside each module doc card
- <!-- AUTO-DASHBOARD-METRICS:START --> ... <!-- AUTO-DASHBOARD-METRICS:END --> inside WORK_DASHBOARD.md
"""

from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import os
from pathlib import Path
import re
import sys
from typing import Any

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

import validate_code_rules as vcr  # noqa: E402

AUTO_INDEX_START = "<!-- AUTO-INDEX:START -->"
AUTO_INDEX_END = "<!-- AUTO-INDEX:END -->"
DASHBOARD_METRICS_START = "<!-- AUTO-DASHBOARD-METRICS:START -->"
DASHBOARD_METRICS_END = "<!-- AUTO-DASHBOARD-METRICS:END -->"

ALL_REQS_ORDERED: list[tuple[str, str, str]] = [
    ("FR-101", "연구자 고급 필터 검색", "v1.0"),
    ("FR-102", "시드 메타데이터 정규화 적재·병합", "v1.0"),
    ("FR-103", "사용자 주도 실시간 DOI/arXiv 유입", "v2.3"),
    ("FR-104", "OpenAlex S3 대량 ETL & 증분·병합 동기화", "v2.1"),
    ("FR-201", "자연어 → 구조화 필터 프리셋 변환", "v1.1"),
    ("FR-202", "고속 Dry-Run 미리보기", "v1.1"),
    ("FR-203", "과소 결과(0건) 방지 조건 자동 완화", "v1.1"),
    ("FR-301", "2단계 엣지 가중치 산정·가지치기", "v1.1"),
    ("FR-302", "사이클 제거·읽기 순서 트리 투영", "v1.1"),
    ("FR-303", "인용 문맥·지지/반박 분류 & 주경로(SPC)", "v2.2"),
    ("FR-304", "Co-citation/Bibliographic Coupling & 철회 폭발 반경", "v2.2"),
    ("FR-401", "단일 논문 완결형 5축 저자 관점 추출", "v1.0/v1.2/v2.0"),
    ("FR-402", "문장 ID 기반 원문 근거 검증·신뢰도 배지", "v1.2"),
    ("FR-403", "다중 논문 5축 비교 매트릭스(Diff Lens)", "v2.3"),
    ("FR-404", "저자 관점 진화 궤적 (AUTHOR_TRAJECTORY)", "v2.3"),
    ("FR-501", "외부 소스 중앙 Rate Limit·배치 병합·예산 통제", "v1.1"),
    ("FR-502", "중복 분석 방지(Short-Lock+Lease)·비동기 상태 관리", "v1.1~v1.2"),
    ("FR-503", "비동기 작업 SSE 진행률 스트리밍 & 유실 복구", "v2.4"),
    ("FR-504", "운영급 DLQ 조회 및 멱등 수동/일괄 재처리", "v2.5"),
    ("FR-601", "영속 연구 워크스페이스·PRISMA 스크리닝·워치리스트", "v2.6"),
    ("FR-602", "Read-Only CiteLens MCP 서버 (AI 에이전트 연동)", "v2.6"),
    ("NFR-01", "응답 지연 (필터/Dry-Run p95 200ms / E2E 2.5s)", "v1.1"),
    ("NFR-02", "응답 지연 (3홉 트리 p95 500ms / 캐시 50ms)", "v1.1"),
    ("NFR-03", r"비용·호출 안전성 (429 0건, 일 \$0.95 하드캡)", "v1.1"),
    ("NFR-04", "정합성·환각 방어 (0건율 0%, 검증률 100%)", "v1.1~v1.2"),
    ("NFR-05", "장애 격리·가용성 (20% 장애 시 99%+)", "v1.2"),
    ("NFR-06", "관측성·진화 추적 (메트릭 + ADR + 거버넌스)", "Phase 0~v2.0"),
    ("NFR-07", "저작권 컴플라이언스 (OA 전용·단문 스니펫)", "v1.0~v1.2"),
    ("NFR-08", "대규모 실데이터 확장성 (100K~500K)", "v2.1"),
    ("NFR-09", "OWASP API Security Top 10 (API4/5/7/10)", "v2.5"),
    ("NFR-10", "카오스 복원력·분산 추적·수평 확장성", "v2.5~v2.6"),
]

TS_EXPORT_SYMBOL_RE = re.compile(
    r"^\s*export\s+(?:default\s+)?(?:async\s+)?(?:function|class|interface|type|const|enum)\s+([A-Za-z_]\w*)",
    re.MULTILINE,
)


def sha256_text(text: str) -> str:
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def normalize_endpoint(ep: str) -> str:
    """Normalize HTTP method + path template for cross-stack matching."""
    cleaned = " ".join(ep.strip().split())
    # Strip optional query string
    cleaned = cleaned.split("?", 1)[0]
    parts = cleaned.split(" ", 1)
    if len(parts) == 2 and parts[0].upper() in {"GET", "POST", "PUT", "PATCH", "DELETE"}:
        method = parts[0].upper()
        path = parts[1].strip()
    else:
        method = "ANY"
        path = cleaned
    # Normalize ${paperId} or {paperId} or :paperId -> {param}
    path = re.sub(r"\$\{[^}]+\}", "{param}", path)
    path = re.sub(r"\{[^}]+\}", "{param}", path)
    path = re.sub(r":[A-Za-z_]\w*", "{param}", path)
    path = path.rstrip("/") or "/"
    return f"{method} {path}"


def extract_java_symbols(content: str, rel_posix: str) -> tuple[str | None, list[str], list[str]]:
    pkg_match = vcr.JAVA_PACKAGE_RE.search(content)
    pkg = pkg_match.group(1) if pkg_match else None
    type_names: list[str] = []
    for _ln, _raw, code in vcr.iter_code_lines(content, "java"):
        if code and not code[0].isspace():
            m = vcr.JAVA_PUBLIC_TYPE_RE.match(code)
            if m:
                type_names.append(m.group(1))
    if not type_names:
        type_names.append(Path(rel_posix).stem)
    fqcn_list = [f"{pkg}.{t}" for t in type_names] if pkg else type_names
    imports: list[str] = []
    for _ln, _raw, code in vcr.iter_code_lines(content, "java"):
        im = vcr.JAVA_IMPORT_RE.match(code)
        if im:
            imports.append(im.group(1))
    return pkg, sorted(set(fqcn_list + type_names)), sorted(set(imports))


def extract_ts_symbols_and_imports(content: str, rel_posix: str) -> tuple[list[str], list[str]]:
    symbols = sorted(set(TS_EXPORT_SYMBOL_RE.findall(content)))
    stem = Path(rel_posix).stem
    if stem and stem not in symbols:
        symbols.append(stem)
    resolved_imports: list[str] = []
    for _ln, spec in vcr.extract_ts_import_specifiers(content):
        if spec.startswith("@/") or spec.startswith("."):
            resolved_imports.append(vcr.resolve_ts_virtual_path(rel_posix, spec))
    return sorted(set(symbols)), sorted(set(resolved_imports))


def discover_test_files(repo_root: Path) -> list[tuple[str, str]]:
    """Return list of (rel_posix, content) for backend and frontend tests."""
    tests: list[tuple[str, str]] = []
    backend_test = repo_root / "backend" / "src" / "test"
    if backend_test.is_dir():
        for p in sorted(backend_test.rglob("*.java")):
            if p.is_file():
                try:
                    tests.append((p.relative_to(repo_root).as_posix(), p.read_text(encoding="utf-8")))
                except OSError:
                    pass
    frontend_src = repo_root / "frontend" / "src"
    if frontend_src.is_dir():
        for p in sorted(frontend_src.rglob("*")):
            if p.is_file() and any(
                p.name.endswith(suf) for suf in (".test.ts", ".test.tsx", ".spec.ts", ".spec.tsx")
            ):
                try:
                    tests.append((p.relative_to(repo_root).as_posix(), p.read_text(encoding="utf-8")))
                except OSError:
                    pass
    return tests


def build_index(repo_root: Path) -> dict[str, Any]:
    repo_root = repo_root.resolve()
    prod_files = vcr.iter_production_files(repo_root)

    raw_nodes: dict[str, dict[str, Any]] = {}
    fqcn_to_id: dict[str, str] = {}
    package_to_ids: dict[str, list[str]] = {}
    ts_path_to_id: dict[str, str] = {}

    for path in prod_files:
        rel_posix = path.relative_to(repo_root).as_posix()
        lang = vcr.classify_production_file(rel_posix)
        if not lang:
            continue
        try:
            content = path.read_text(encoding="utf-8")
        except OSError:
            continue
        headers = vcr.parse_header(content)
        comp_id = headers.get("id")
        if not comp_id:
            continue
        feature = headers.get("feature", "")
        layer = headers.get("layer", "")
        doc_rel = vcr.normalize_rel_path(headers.get("doc", ""))
        reqs = [r.strip() for r in (headers.get("reqs") or "").split(",") if r.strip()]
        db_tables = sorted(set(t.lower() for t in vcr.split_csv(headers.get("db-tables"))))
        endpoints = sorted(set(vcr.split_csv(headers.get("endpoints"))))
        declared_deps = sorted(set(vcr.split_csv(headers.get("depends-on"))))

        symbols: list[str] = []
        raw_imports: list[str] = []
        java_pkg: str | None = None

        if lang == "java":
            java_pkg, symbols, raw_imports = extract_java_symbols(content, rel_posix)
            if java_pkg:
                package_to_ids.setdefault(java_pkg, []).append(comp_id)
                for sym in symbols:
                    if "." in sym:
                        fqcn_to_id[sym] = comp_id
        elif lang == "ts":
            symbols, raw_imports = extract_ts_symbols_and_imports(content, rel_posix)
            no_ext = re.sub(r"\.(ts|tsx)$", "", rel_posix)
            ts_path_to_id[rel_posix] = comp_id
            ts_path_to_id[no_ext] = comp_id
            if no_ext.endswith("/index"):
                ts_path_to_id[no_ext[: -len("/index")]] = comp_id
        elif lang == "sql":
            symbols = [Path(rel_posix).stem] + db_tables

        raw_nodes[comp_id] = {
            "id": comp_id,
            "file": rel_posix,
            "language": lang,
            "doc": doc_rel,
            "feature": feature,
            "layer": layer,
            "pattern": headers.get("pattern", "SQL Migration" if lang == "sql" else ""),
            "role": headers.get("role", ""),
            "reqs": sorted(set(reqs)),
            "db_tables": db_tables,
            "endpoints": endpoints,
            "normalized_endpoints": sorted(set(normalize_endpoint(ep) for ep in endpoints)),
            "declared_depends_on": declared_deps,
            "imported_depends_on": [],
            "depends_on": [],
            "used_by": [],
            "cross_stack_links": [],
            "tests": [],
            "symbols": symbols,
            "line_count": len(content.splitlines()),
            "sha256": sha256_text(content),
            "_raw_imports": raw_imports,
            "_java_pkg": java_pkg,
        }

    # Resolve code imports to Component IDs
    for comp_id, node in raw_nodes.items():
        imported_ids: set[str] = set()
        if node["language"] == "java":
            for imp in node["_raw_imports"]:
                if imp in fqcn_to_id:
                    target = fqcn_to_id[imp]
                    if target != comp_id:
                        imported_ids.add(target)
                elif imp.endswith(".*"):
                    pkg_prefix = imp[:-2]
                    for target in package_to_ids.get(pkg_prefix, []):
                        if target != comp_id:
                            imported_ids.add(target)
        elif node["language"] == "ts":
            for target_base in node["_raw_imports"]:
                for candidate in (
                    target_base,
                    f"{target_base}.ts",
                    f"{target_base}.tsx",
                    f"{target_base}/index.ts",
                    f"{target_base}/index.tsx",
                ):
                    if candidate in ts_path_to_id:
                        target = ts_path_to_id[candidate]
                        if target != comp_id:
                            imported_ids.add(target)
                        break
        node["imported_depends_on"] = sorted(imported_ids)
        node["depends_on"] = sorted(set(node["declared_depends_on"]) | imported_ids)

    # Reverse `used_by`
    used_by_map: dict[str, set[str]] = {cid: set() for cid in raw_nodes}
    edges: list[dict[str, str]] = []
    seen_edges: set[tuple[str, str, str]] = set()

    for comp_id, node in sorted(raw_nodes.items()):
        for target_id in node["imported_depends_on"]:
            key = (comp_id, target_id, "code_import")
            if key not in seen_edges:
                seen_edges.add(key)
                edges.append({"from": comp_id, "to": target_id, "type": "code_import"})
        for target_id in node["declared_depends_on"]:
            if target_id not in node["imported_depends_on"]:
                key = (comp_id, target_id, "declared")
                if key not in seen_edges:
                    seen_edges.add(key)
                    edges.append({"from": comp_id, "to": target_id, "type": "declared"})
        for target_id in node["depends_on"]:
            if target_id in used_by_map:
                used_by_map[target_id].add(comp_id)

    # Cross-stack links (shared REST endpoint & shared DB table)
    endpoint_index: dict[str, list[str]] = {}
    table_index: dict[str, list[str]] = {}
    for comp_id, node in sorted(raw_nodes.items()):
        for norm_ep in node["normalized_endpoints"]:
            endpoint_index.setdefault(norm_ep, []).append(comp_id)
        for tbl in node["db_tables"]:
            table_index.setdefault(tbl, []).append(comp_id)

    cross_map: dict[str, dict[tuple[str, str, str], dict[str, str]]] = {cid: {} for cid in raw_nodes}
    for norm_ep, members in sorted(endpoint_index.items()):
        if len(members) < 2:
            continue
        for i, a in enumerate(members):
            for b in members[i + 1 :]:
                cross_map[a][(b, "shared_endpoint", norm_ep)] = {
                    "id": b,
                    "reason": "shared_endpoint",
                    "detail": norm_ep,
                }
                cross_map[b][(a, "shared_endpoint", norm_ep)] = {
                    "id": a,
                    "reason": "shared_endpoint",
                    "detail": norm_ep,
                }
                edge_key = (a, b, "shared_endpoint")
                if edge_key not in seen_edges:
                    seen_edges.add(edge_key)
                    edges.append({"from": a, "to": b, "type": "shared_endpoint"})

    for tbl, members in sorted(table_index.items()):
        if len(members) < 2:
            continue
        for i, a in enumerate(members):
            for b in members[i + 1 :]:
                cross_map[a][(b, "shared_db_table", tbl)] = {
                    "id": b,
                    "reason": "shared_db_table",
                    "detail": tbl,
                }
                cross_map[b][(a, "shared_db_table", tbl)] = {
                    "id": a,
                    "reason": "shared_db_table",
                    "detail": tbl,
                }
                edge_key = (a, b, "shared_db_table")
                if edge_key not in seen_edges:
                    seen_edges.add(edge_key)
                    edges.append({"from": a, "to": b, "type": "shared_db_table"})

    # Discover test associations
    test_files = discover_test_files(repo_root)
    for comp_id, node in sorted(raw_nodes.items()):
        primary_tokens = {comp_id}
        if node["language"] == "java":
            for sym in node["symbols"]:
                if "." not in sym and len(sym) >= 3:
                    primary_tokens.add(sym)
        elif node["language"] == "ts":
            stem = Path(node["file"]).stem
            if len(stem) >= 3:
                primary_tokens.add(stem)
        matched_tests: set[str] = set()
        for test_rel, test_content in test_files:
            if any(re.search(rf"\b{re.escape(tok)}\b", test_content) for tok in primary_tokens):
                matched_tests.add(test_rel)
        node["tests"] = sorted(matched_tests)
        node["used_by"] = sorted(used_by_map[comp_id])
        node["cross_stack_links"] = [
            cross_map[comp_id][k] for k in sorted(cross_map[comp_id].keys())
        ]

    # Build clean public nodes (strip private keys)
    nodes: dict[str, dict[str, Any]] = {}
    for comp_id in sorted(raw_nodes.keys()):
        n = dict(raw_nodes[comp_id])
        n.pop("_raw_imports", None)
        n.pop("_java_pkg", None)
        nodes[comp_id] = n

    # Inverted indexes
    by_feature: dict[str, list[str]] = {}
    by_requirement: dict[str, list[str]] = {}
    by_layer: dict[str, list[str]] = {}
    by_symbol: dict[str, list[str]] = {}
    by_language: dict[str, int] = {}

    for comp_id, n in sorted(nodes.items()):
        by_feature.setdefault(n["feature"], []).append(comp_id)
        by_layer.setdefault(n["layer"], []).append(comp_id)
        by_language[n["language"]] = by_language.get(n["language"], 0) + 1
        for req in n["reqs"]:
            by_requirement.setdefault(req, []).append(comp_id)
        for sym in n["symbols"]:
            by_symbol.setdefault(sym, []).append(comp_id)

    sorted_edges = sorted(edges, key=lambda e: (e["from"], e["to"], e["type"]))

    summary = {
        "component_count": len(nodes),
        "feature_count": len(by_feature),
        "edge_count": len(sorted_edges),
        "test_file_count": len(test_files),
        "by_feature": {k: len(v) for k, v in sorted(by_feature.items())},
        "by_layer": {k: len(v) for k, v in sorted(by_layer.items())},
        "by_language": dict(sorted(by_language.items())),
        "db_table_count": len(table_index),
        "endpoint_count": len(endpoint_index),
    }

    return {
        "schema_version": 1,
        "generated_at": dt.datetime.now().astimezone().isoformat(timespec="seconds"),
        "summary": summary,
        "nodes": nodes,
        "edges": sorted_edges,
        "by_feature": {k: sorted(v) for k, v in sorted(by_feature.items())},
        "by_requirement": {k: sorted(v) for k, v in sorted(by_requirement.items())},
        "by_layer": {k: sorted(v) for k, v in sorted(by_layer.items())},
        "by_symbol": {k: sorted(set(v)) for k, v in sorted(by_symbol.items())},
        "by_db_table": {k: sorted(v) for k, v in sorted(table_index.items())},
        "by_endpoint": {k: sorted(v) for k, v in sorted(endpoint_index.items())},
    }


def semantic_index_dict(data: dict[str, Any]) -> dict[str, Any]:
    copy = dict(data)
    copy.pop("generated_at", None)
    return copy


def rel_link(from_file: Path, to_file: Path) -> str:
    return os.path.relpath(to_file, start=from_file.parent).replace("\\", "/")


def render_doc_auto_index(repo_root: Path, node: dict[str, Any], nodes: dict[str, dict[str, Any]]) -> str:
    doc_abs = repo_root / node["doc"]
    lines: list[str] = [
        AUTO_INDEX_START,
        "> 이 블록은 `index_codebase.py --sync`가 자동 생성·갱신합니다. 수동 편집하지 마세요.",
        "",
        f"- **Component ID:** `{node['id']}`",
        f"- **소스 파일:** [`{node['file']}`]({rel_link(doc_abs, repo_root / node['file'])}) (`{node['line_count']}줄`, `{node['language']}`)",
        f"- **Bounded Context / Layer:** `{node['feature']}` / `{node['layer']}`",
        f"- **요구사항:** {', '.join(f'`{r}`' for r in node['reqs']) if node['reqs'] else '없음'}",
        "",
        "### 정방향 의존 문서 (`depends_on`)",
    ]

    if node["depends_on"]:
        for target_id in node["depends_on"]:
            target = nodes.get(target_id)
            if target:
                tag = "code_import" if target_id in node["imported_depends_on"] else "declared"
                lines.append(
                    f"- [`{target_id}`]({rel_link(doc_abs, repo_root / target['doc'])}) "
                    f"— {target['role']} (`{target['feature']}/{target['layer']}`, `{tag}`)"
                )
            else:
                lines.append(f"- `{target_id}` *(미등록 참조)*")
    else:
        lines.append("- 없음 (`none`)")

    lines.extend(["", "### 역참조 호출 문서 (`used_by` — 수정 시 영향 대상)"])
    if node["used_by"]:
        for caller_id in node["used_by"]:
            caller = nodes.get(caller_id)
            if caller:
                lines.append(
                    f"- [`{caller_id}`]({rel_link(doc_abs, repo_root / caller['doc'])}) "
                    f"— {caller['role']} (`{caller['feature']}/{caller['layer']}`)"
                )
            else:
                lines.append(f"- `{caller_id}`")
    else:
        lines.append("- 없음 (진입점 또는 리프 컴포넌트)")

    lines.extend(["", "### 크로스스택 / 공유 리소스 연관 문서"])
    if node["cross_stack_links"]:
        for link in node["cross_stack_links"]:
            peer = nodes.get(link["id"])
            label = "공유 엔드포인트" if link["reason"] == "shared_endpoint" else "공유 DB 테이블"
            if peer:
                lines.append(
                    f"- [`{link['id']}`]({rel_link(doc_abs, repo_root / peer['doc'])}) "
                    f"— {label} `{link['detail']}` (`{peer['feature']}/{peer['layer']}`)"
                )
            else:
                lines.append(f"- `{link['id']}` — {label} `{link['detail']}`")
    else:
        lines.append("- 없음")

    lines.extend(["", "### 연관 테스트 파일"])
    if node["tests"]:
        for t_rel in node["tests"]:
            lines.append(f"- [`{t_rel}`]({rel_link(doc_abs, repo_root / t_rel)})")
    else:
        lines.append("- 자동 매칭된 테스트 파일 없음")

    lines.append(AUTO_INDEX_END)
    return "\n".join(lines)


def replace_marker_block(original: str, start_marker: str, end_marker: str, new_block: str) -> str:
    pattern = re.compile(
        re.escape(start_marker) + r"[\s\S]*?" + re.escape(end_marker),
        re.MULTILINE,
    )
    if pattern.search(original):
        return pattern.sub(lambda _m: new_block, original, count=1)
    suffix = "\n\n" if original and not original.endswith("\n\n") else ""
    if original and not original.endswith("\n"):
        suffix = "\n\n"
    return original + suffix + new_block + "\n"


def render_index_md(index_data: dict[str, Any]) -> str:
    s = index_data["summary"]
    nodes = index_data["nodes"]
    lines = [
        "# CiteLens 코드 맵 인덱스 (`INDEX.md`)",
        "",
        "> 자동 생성 파일입니다. 직접 수정하지 말고 `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync`를 실행하세요.",
        "",
        "## 1. 현황 요약",
        "",
        "| 지표 | 값 |",
        "| --- | --- |",
        f"| 등록 컴포넌트 수 | `{s['component_count']}` |",
        f"| 활성 Feature (Bounded Context) 수 | `{s['feature_count']}` |",
        f"| 정방향/크로스스택 의존 엣지 수 | `{s['edge_count']}` |",
        f"| 공유 DB 테이블 / REST 엔드포인트 | `{s['db_table_count']}` / `{s['endpoint_count']}` |",
        f"| 감지된 테스트 파일 수 | `{s['test_file_count']}` |",
        "",
        "## 2. Feature / Layer별 컴포넌트 카탈로그",
        "",
    ]

    if not nodes:
        lines.append(
            "_현재 `Phase 0` 설계·거버넌스 구축 단계로 등록된 프로덕션 소스 코드가 없습니다. "
            "`v1.0` 구현 착수 시 `@citelens-*` 헤더와 코드 문서 카드를 추가하고 `index_codebase.py --sync`를 실행하면 자동 채워집니다._"
        )
        lines.append("")
    else:
        for feature in sorted(index_data["by_feature"].keys()):
            cids = index_data["by_feature"][feature]
            lines.append(f"### Feature: `{feature}` ({len(cids)})")
            lines.append("")
            lines.append("| ID | Layer | 패턴 | 역할 | 소스 파일 | 코드 문서 | Fan-In |")
            lines.append("| --- | --- | --- | --- | --- | --- | --- |")
            for cid in cids:
                n = nodes[cid]
                doc_link = os.path.relpath(n["doc"], start="docs/code-map").replace("\\", "/")
                src_link = os.path.relpath(n["file"], start="docs/code-map").replace("\\", "/")
                lines.append(
                    f"| `{cid}` | `{n['layer']}` | `{n['pattern']}` | {n['role']} "
                    f"| [`{Path(n['file']).name}`]({src_link}) | [문서]({doc_link}) | `{len(n['used_by'])}` |"
                )
            lines.append("")

    lines.extend(
        [
            "## 3. 요구사항(`FR`/`NFR`) 추적 매트릭스",
            "",
            "| ID | 요구사항명 | 도입 버전 | 구현 컴포넌트 |",
            "| --- | --- | --- | --- |",
        ]
    )
    by_req = index_data["by_requirement"]
    for req_id, title, version in ALL_REQS_ORDERED:
        cids = by_req.get(req_id, [])
        if cids:
            rendered = ", ".join(
                f"[`{cid}`]({os.path.relpath(nodes[cid]['doc'], start='docs/code-map').replace(os.sep, '/')})"
                for cid in cids
            )
        else:
            rendered = "미구현 (`Phase 0`)"
        lines.append(f"| `{req_id}` | {title} | `{version}` | {rendered} |")

    lines.append("")
    return "\n".join(lines)


def render_dependency_graph_md(index_data: dict[str, Any]) -> str:
    nodes = index_data["nodes"]
    edges = index_data["edges"]
    lines = [
        "# CiteLens 의존성 그래프 (`DEPENDENCY_GRAPH.md`)",
        "",
        "> 자동 생성 파일입니다. 직접 수정하지 말고 `python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync`를 실행하세요.",
        "",
    ]

    if not nodes:
        lines.extend(
            [
                "## 현재 상태 (`Phase 0`)",
                "",
                "등록된 프로덕션 코드가 아직 없습니다. 아래 다이어그램은 규칙으로 강제되는 목표 Feature/Hexagonal 경계 구조입니다.",
                "",
                "```mermaid",
                "flowchart LR",
                '    subgraph FE["Frontend (React 18 + TS)"]',
                '        CMP["components"] --> HOK["hooks"] --> API["api"] --> MDL["model"]',
                "    end",
                '    subgraph BE["Backend (Java 21 + Spring Boot 3.3+)"]',
                '        AIN["adapter-in"] --> PIN["port-in"]',
                '        APP["application"] --> PIN',
                '        APP --> POU["port-out"]',
                '        APP --> DOM["domain (Pure Java)"]',
                '        AOU["adapter-out"] --> POU',
                '        AOU --> DOM',
                "    end",
                '    API -.->|"shared_endpoint"| AIN',
                '    AOU -.->|"shared_db_table"| SQL[("migration SQL")]',
                "```",
                "",
                "## 고영향도(High Fan-In) 핵심 모듈",
                "",
                "- 현재 등록된 모듈 없음 (`0`개).",
                "",
            ]
        )
        return "\n".join(lines)

    # Feature-level graph
    feat_edges: set[tuple[str, str]] = set()
    for e in edges:
        src = nodes.get(e["from"])
        dst = nodes.get(e["to"])
        if src and dst and src["feature"] != dst["feature"]:
            feat_edges.add((src["feature"], dst["feature"]))

    lines.extend(["## 1. Feature 간 의존성 그래프", "", "```mermaid", "flowchart LR"])
    for feat in sorted(index_data["by_feature"].keys()):
        lines.append(f'    F_{feat}["{feat}"]')
    for src_f, dst_f in sorted(feat_edges):
        lines.append(f"    F_{src_f} --> F_{dst_f}")
    lines.extend(["```", ""])

    # Component-level graph
    lines.extend(["## 2. 컴포넌트 의존성 및 크로스스택 그래프", "", "```mermaid", "flowchart LR"])
    for cid, n in sorted(nodes.items()):
        safe_id = cid.replace("-", "_")
        label = f"{cid} ({n['feature']}/{n['layer']})"
        lines.append(f'    {safe_id}["{label}"]')
    for e in edges:
        if e["from"] not in nodes or e["to"] not in nodes:
            continue
        s = e["from"].replace("-", "_")
        t = e["to"].replace("-", "_")
        if e["type"] in ("code_import", "declared"):
            lines.append(f"    {s} --> {t}")
        elif e["type"] == "shared_endpoint":
            lines.append(f'    {s} -.->|"endpoint"| {t}')
        elif e["type"] == "shared_db_table":
            lines.append(f'    {s} -.->|"table"| {t}')
    lines.extend(["```", ""])

    # High Fan-In table
    ranked = sorted(
        nodes.values(),
        key=lambda n: (-len(n["used_by"]), -len(n["cross_stack_links"]), n["id"]),
    )
    lines.extend(
        [
            "## 3. 고영향도(High Fan-In) 핵심 모듈 및 폭발 반경",
            "",
            "| Component ID | Feature / Layer | 직속 역참조 (`used_by`) | 크로스스택 링크 | 연관 테스트 |",
            "| --- | --- | --- | --- | --- |",
        ]
    )
    for n in ranked[:15]:
        lines.append(
            f"| `{n['id']}` | `{n['feature']}/{n['layer']}` | `{len(n['used_by'])}` "
            f"| `{len(n['cross_stack_links'])}` | `{len(n['tests'])}` |"
        )
    lines.append("")
    return "\n".join(lines)


def render_dashboard_metrics(index_data: dict[str, Any]) -> str:
    s = index_data["summary"]
    phase_note = (
        "Phase 0 (거버넌스·설계 기반 구축 중 — 프로덕션 코드 0개)"
        if s["component_count"] == 0
        else f"활성 컴포넌트 {s['component_count']}개 인덱싱 완료"
    )
    lines = [
        DASHBOARD_METRICS_START,
        "> 이 블록은 `index_codebase.py --sync`가 자동 갱신합니다.",
        "",
        "| 지표 | 현재 값 | 비고 |",
        "| --- | --- | --- |",
        f"| 아키텍처 상태 | `{phase_note}` | [코드 맵 인덱스](docs/code-map/INDEX.md) |",
        f"| 등록 컴포넌트 / Feature | `{s['component_count']}` / `{s['feature_count']}` | 목표 Bounded Context 7개 |",
        f"| 정방향·크로스스택 엣지 | `{s['edge_count']}` | DB 테이블 `{s['db_table_count']}` · 엔드포인트 `{s['endpoint_count']}` |",
        f"| 자동 매칭 테스트 파일 | `{s['test_file_count']}` | `backend/src/test`, `frontend/src/**/*.test.*` |",
        DASHBOARD_METRICS_END,
    ]
    return "\n".join(lines)


def compute_expected_outputs(repo_root: Path, index_data: dict[str, Any]) -> dict[str, str]:
    outputs: dict[str, str] = {}
    index_json_path = repo_root / "docs" / "code-map" / "INDEX.json"

    # Preserve generated_at if semantic content is unchanged
    effective_data = dict(index_data)
    if index_json_path.is_file():
        try:
            existing_json = json.loads(index_json_path.read_text(encoding="utf-8"))
            if semantic_index_dict(existing_json) == semantic_index_dict(index_data):
                effective_data["generated_at"] = existing_json.get(
                    "generated_at", index_data["generated_at"]
                )
        except Exception:
            pass

    outputs["docs/code-map/INDEX.json"] = json.dumps(effective_data, ensure_ascii=False, indent=2, sort_keys=True) + "\n"
    outputs["docs/code-map/INDEX.md"] = render_index_md(effective_data)
    outputs["docs/code-map/DEPENDENCY_GRAPH.md"] = render_dependency_graph_md(effective_data)

    nodes = effective_data["nodes"]
    for comp_id, node in sorted(nodes.items()):
        doc_rel = node["doc"]
        doc_abs = repo_root / doc_rel
        if doc_abs.is_file():
            orig = doc_abs.read_text(encoding="utf-8")
            block = render_doc_auto_index(repo_root, node, nodes)
            outputs[doc_rel] = replace_marker_block(orig, AUTO_INDEX_START, AUTO_INDEX_END, block)

    dashboard_path = repo_root / "WORK_DASHBOARD.md"
    if dashboard_path.is_file():
        orig = dashboard_path.read_text(encoding="utf-8")
        if DASHBOARD_METRICS_START in orig and DASHBOARD_METRICS_END in orig:
            block = render_dashboard_metrics(effective_data)
            outputs["WORK_DASHBOARD.md"] = replace_marker_block(
                orig, DASHBOARD_METRICS_START, DASHBOARD_METRICS_END, block
            )

    return outputs


def find_drifts(repo_root: Path, index_data: dict[str, Any] | None = None) -> list[str]:
    repo_root = repo_root.resolve()
    data = index_data if index_data is not None else build_index(repo_root)
    expected = compute_expected_outputs(repo_root, data)
    drifts: list[str] = []
    for rel_path, expected_content in sorted(expected.items()):
        abs_path = repo_root / rel_path
        if not abs_path.is_file():
            drifts.append(rel_path)
            continue
        actual_content = abs_path.read_text(encoding="utf-8")
        if rel_path == "docs/code-map/INDEX.json":
            try:
                actual_obj = json.loads(actual_content)
                expected_obj = json.loads(expected_content)
                if semantic_index_dict(actual_obj) != semantic_index_dict(expected_obj):
                    drifts.append(rel_path)
            except json.JSONDecodeError:
                drifts.append(rel_path)
        else:
            if actual_content != expected_content:
                drifts.append(rel_path)
    return drifts


def sync_index(repo_root: Path) -> list[str]:
    repo_root = repo_root.resolve()
    data = build_index(repo_root)
    expected = compute_expected_outputs(repo_root, data)
    updated: list[str] = []
    for rel_path, content in sorted(expected.items()):
        abs_path = repo_root / rel_path
        abs_path.parent.mkdir(parents=True, exist_ok=True)
        if abs_path.is_file() and abs_path.read_text(encoding="utf-8") == content:
            continue
        abs_path.write_text(content, encoding="utf-8")
        updated.append(rel_path)
    return updated


def main() -> int:
    parser = argparse.ArgumentParser(description="Build, sync, or verify CiteLens bidirectional code index.")
    parser.add_argument("--repo-root", default=None, help="프로젝트 루트 경로 (생략 시 자동 계산)")
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--sync", action="store_true", help="인덱스·문서 AUTO-INDEX·대시보드 메트릭 갱신")
    mode.add_argument("--check", action="store_true", help="현재 인덱스/문서 드리프트 여부만 검사")
    args = parser.parse_args()

    repo_root = (
        Path(args.repo_root).resolve()
        if args.repo_root
        else Path(__file__).resolve().parents[4]
    )

    if args.sync:
        updated = sync_index(repo_root)
        if updated:
            print(f"[OK] 동기화 완료 ({len(updated)}개 파일 갱신):")
            for path in updated:
                print(f"  - {path}")
        else:
            print("[OK] 모든 코드 인덱스 및 문서가 이미 최신 상태입니다.")
        return 0

    drifts = find_drifts(repo_root)
    if drifts:
        print(f"[FAIL] 인덱스/코드 문서 드리프트 {len(drifts)}건:")
        for path in drifts:
            print(f"  - {path}")
        print("해결: python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync")
        return 1
    print("[OK] 코드 인덱스·문서 AUTO-INDEX·대시보드 메트릭이 모두 최신 상태입니다.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
