#!/usr/bin/env python3
"""CiteLens static architecture, OOP, header, code-doc, and index validator.

Single source of truth imported by:
- pre_write_guard.py (PreToolUse real-time block)
- index_codebase.py (shared taxonomy & header parser)
- stop_hook.py (Stop gate)
- .githooks/pre-commit (commit gate)
"""

from __future__ import annotations

import argparse
import json
from pathlib import Path
import re
import sys
from typing import Any

FEATURES: dict[str, str] = {
    "shared": "SHR",
    "paper": "PPR",
    "filterassist": "FLT",
    "dependencytree": "TRE",
    "lens": "LNS",
    "ingestion": "ING",
    "analysisjob": "JOB",
}

BACKEND_LAYERS: dict[str, str] = {
    "domain": "DOM",
    "port-in": "PIN",
    "port-out": "POU",
    "application": "APP",
    "adapter-in": "AIN",
    "adapter-out": "AOU",
    "config": "CFG",
}

FRONTEND_LAYERS: dict[str, str] = {
    "model": "MDL",
    "api": "API",
    "hooks": "HOK",
    "components": "CMP",
    "config": "CFG",
}

SQL_LAYERS: dict[str, str] = {
    "migration": "SQL",
}

ALL_FEATURE_CODES = "|".join(FEATURES.values())
ALL_LAYER_CODES = "|".join(
    sorted(set(BACKEND_LAYERS.values()) | set(FRONTEND_LAYERS.values()) | set(SQL_LAYERS.values()))
)
ID_REGEX = re.compile(rf"^CL-({ALL_FEATURE_CODES})-({ALL_LAYER_CODES})-\d{{3}}$")
REQ_TOKEN_RE = re.compile(r"^(FR-\d{3}|NFR-\d{2}|INFRA|SHARED)$")
ALLOW_LARGE_RE = re.compile(r"^ADR-\d{3}\s+.+")
HEADER_TAG_RE = re.compile(r"@citelens-([a-z][a-z0-9-]*)\s*:\s*(.+)")

DOMAIN_FORBIDDEN_IMPORT_PREFIXES = (
    "org.springframework.",
    "jakarta.persistence.",
    "javax.persistence.",
    "org.hibernate.",
    "com.fasterxml.jackson.",
    "io.github.resilience4j.",
    "java.sql.",
    "javax.sql.",
)

JAVA_LINE_CAP = 250
TS_LINE_CAP = 220

TS_EXEMPT_SUFFIXES = (".test.ts", ".test.tsx", ".spec.ts", ".spec.tsx", ".d.ts")

JAVA_PUBLIC_TYPE_RE = re.compile(
    r"^public\s+(?:final\s+|abstract\s+|sealed\s+|non-sealed\s+)?(?:class|interface|record|enum)\s+(\w+)"
)
JAVA_IMPORT_RE = re.compile(r"^\s*import\s+(?:static\s+)?([A-Za-z0-9_.*]+)\s*;")
JAVA_EXTENDS_RE = re.compile(r"\bclass\s+\w+(?:\s*<[^>{]*>)?[^{]*\bextends\s+(\w+)")
JAVA_PACKAGE_RE = re.compile(r"^\s*package\s+([A-Za-z0-9_.]+)\s*;", re.MULTILINE)
JAVA_METHOD_SIG_RE = re.compile(
    r"^\s*public\s+(?:(?:static|final|synchronized|default|abstract)\s+)*"
    r"(?:<[^>]+>\s+)?"
    r"([A-Za-z_][\w<>,\s\[\]?]*?)\s+"
    r"([a-zA-Z_]\w*)\s*\("
)

TS_IMPORT_FROM_RE = re.compile(
    r"""(?:import|export)\s+(?:type\s+)?(?:[\s\S]*?\s+from\s+)?['"]([^'"]+)['"]""",
    re.MULTILINE,
)
TS_ANY_RE = re.compile(r"(:\s*any\b|\bas\s+any\b|<\s*any\s*>|,\s*any\s*>)")
TS_FETCH_RE = re.compile(r"\bfetch\s*\(")
TS_AXIOS_RE = re.compile(r"\baxios\b")

SKIP_OBJECT_METHODS = {"equals", "hashCode", "toString"}


def normalize_rel_path(rel_path: str) -> str:
    cleaned = rel_path.replace("\\", "/")
    while cleaned.startswith("./"):
        cleaned = cleaned[2:]
    return cleaned.lstrip("/")


def classify_production_file(rel_path: str) -> str | None:
    rel = normalize_rel_path(rel_path)
    if rel.startswith("backend/src/main/java/") and rel.endswith(".java"):
        return "java"
    if rel.startswith("backend/src/main/resources/db/migration/") and rel.endswith(".sql"):
        return "sql"
    if rel.startswith("frontend/src/") and (rel.endswith(".ts") or rel.endswith(".tsx")):
        if any(rel.endswith(suf) for suf in TS_EXEMPT_SUFFIXES):
            return None
        return "ts"
    return None


def split_csv(value: str | None) -> list[str]:
    if not value:
        return []
    items = [part.strip() for part in value.split(",")]
    return [item for item in items if item and item.lower() != "none"]


def parse_header(content: str) -> dict[str, str]:
    tags: dict[str, str] = {}
    lines = content.splitlines()[:45]
    for raw_line in lines:
        m = HEADER_TAG_RE.search(raw_line)
        if not m:
            continue
        key = m.group(1).strip().lower()
        val = m.group(2).strip()
        # Strip closing block comment token if tag sits on same line as `*/`
        val = re.sub(r"\s*\*/\s*$", "", val).strip()
        if key not in tags:
            tags[key] = val
    return tags


def strip_comments_and_strings(line: str, lang: str, in_block_comment: bool) -> tuple[str, bool]:
    """Return (code_only_line, updated_in_block_comment) for Java/TS lines."""
    if lang == "sql":
        idx = line.find("--")
        return (line[:idx] if idx >= 0 else line), False

    out: list[str] = []
    i = 0
    n = len(line)
    in_quote: str | None = None
    while i < n:
        ch = line[i]
        nxt = line[i + 1] if i + 1 < n else ""
        if in_block_comment:
            if ch == "*" and nxt == "/":
                in_block_comment = False
                i += 2
            else:
                i += 1
            continue
        if in_quote:
            if ch == "\\" and i + 1 < n:
                i += 2
                continue
            if ch == in_quote:
                in_quote = None
            i += 1
            continue
        if ch == "/" and nxt == "/":
            break
        if ch == "/" and nxt == "*":
            in_block_comment = True
            i += 2
            continue
        if ch in ('"', "'", "`"):
            in_quote = ch
            out.append(" ")
            i += 1
            continue
        out.append(ch)
        i += 1
    return "".join(out), in_block_comment


def iter_code_lines(content: str, lang: str) -> list[tuple[int, str, str]]:
    """Return list of (1-based line_no, raw_line, code_only_line)."""
    result: list[tuple[int, str, str]] = []
    in_block = False
    for idx, raw in enumerate(content.splitlines(), start=1):
        code, in_block = strip_comments_and_strings(raw, lang, in_block)
        result.append((idx, raw, code))
    return result


def add_violation(
    violations: list[dict[str, Any]],
    code: str,
    rel_posix: str,
    line: int,
    message: str,
) -> None:
    violations.append({"code": code, "file": rel_posix, "line": line, "message": message})


def validate_header(
    rel_posix: str,
    lang: str,
    headers: dict[str, str],
    violations: list[dict[str, Any]],
) -> None:
    required = (
        ("id", "feature", "layer", "role", "reqs", "doc", "db-tables")
        if lang == "sql"
        else ("id", "feature", "layer", "pattern", "role", "reqs", "doc", "depends-on")
    )
    missing = [key for key in required if not headers.get(key)]
    if missing:
        add_violation(
            violations,
            "MISSING_HEADER_TAG",
            rel_posix,
            1,
            f"필수 @citelens-* 헤더 누락: {', '.join(f'@citelens-{k}' for k in missing)}",
        )
        return

    comp_id = headers["id"]
    feature = headers["feature"]
    layer = headers["layer"]
    reqs_raw = headers["reqs"]
    doc_path = normalize_rel_path(headers["doc"])

    if not ID_REGEX.match(comp_id):
        add_violation(
            violations,
            "INVALID_COMPONENT_ID",
            rel_posix,
            1,
            f"@citelens-id 형식 오류: '{comp_id}' (규격: CL-<FEAT>-<LAYER>-<NNN>)",
        )

    if feature not in FEATURES:
        add_violation(
            violations,
            "INVALID_FEATURE",
            rel_posix,
            1,
            f"@citelens-feature '{feature}' 비허용. 허용값: {', '.join(FEATURES.keys())}",
        )
        return

    layer_map = (
        BACKEND_LAYERS if lang == "java" else FRONTEND_LAYERS if lang == "ts" else SQL_LAYERS
    )
    if layer not in layer_map:
        add_violation(
            violations,
            "INVALID_LAYER",
            rel_posix,
            1,
            f"@citelens-layer '{layer}' ({lang}) 비허용. 허용값: {', '.join(layer_map.keys())}",
        )
        return

    expected_prefix = f"CL-{FEATURES[feature]}-{layer_map[layer]}-"
    if not comp_id.startswith(expected_prefix):
        add_violation(
            violations,
            "ID_METADATA_MISMATCH",
            rel_posix,
            1,
            f"@citelens-id '{comp_id}'가 feature({feature})/layer({layer}) 접두어 '{expected_prefix}'와 불일치합니다.",
        )

    expected_doc = f"docs/code-map/modules/{feature}/{comp_id}.md"
    if doc_path != expected_doc:
        add_violation(
            violations,
            "INVALID_DOC_PATH",
            rel_posix,
            1,
            f"@citelens-doc 경로 오류: '{doc_path}' (규격: '{expected_doc}')",
        )

    req_tokens = [tok.strip() for tok in reqs_raw.split(",") if tok.strip()]
    if not req_tokens:
        add_violation(
            violations,
            "INVALID_REQS",
            rel_posix,
            1,
            "@citelens-reqs 값이 비어 있습니다 (예: FR-301, NFR-02 또는 INFRA/SHARED).",
        )
    else:
        bad_reqs = [tok for tok in req_tokens if not REQ_TOKEN_RE.match(tok)]
        if bad_reqs:
            add_violation(
                violations,
                "INVALID_REQS",
                rel_posix,
                1,
                f"@citelens-reqs 토큰 오류: {', '.join(bad_reqs)} (허용: FR-xxx, NFR-xx, INFRA, SHARED)",
            )

    allow_large = headers.get("allow-large")
    if allow_large and not ALLOW_LARGE_RE.match(allow_large):
        add_violation(
            violations,
            "INVALID_ALLOW_LARGE",
            rel_posix,
            1,
            f"@citelens-allow-large는 'ADR-NNN 사유' 형식이어야 합니다: '{allow_large}'",
        )


def count_java_service_public_methods(code_lines: list[tuple[int, str, str]], class_name: str) -> list[tuple[int, str]]:
    """Count non-constructor public methods at top-level class body depth (brace depth == 1)."""
    methods: list[tuple[int, str]] = []
    depth = 0
    for line_no, _raw, code in code_lines:
        stripped = code.strip()
        if depth == 1 and stripped.startswith("public "):
            # Skip nested types or field declarations ending with `;`
            if re.match(r"^public\s+(?:static\s+)?(?:final\s+|sealed\s+|abstract\s+)?(?:class|interface|record|enum)\s+", stripped):
                pass
            else:
                m = JAVA_METHOD_SIG_RE.match(code)
                if m:
                    ret_type = m.group(1).strip()
                    method_name = m.group(2).strip()
                    if method_name != class_name and method_name not in SKIP_OBJECT_METHODS and ret_type:
                        methods.append((line_no, method_name))
        depth += code.count("{") - code.count("}")
    return methods


def validate_java(
    rel_posix: str,
    content: str,
    headers: dict[str, str],
    violations: list[dict[str, Any]],
) -> None:
    lines = content.splitlines()
    line_count = len(lines)
    has_large_waiver = bool(headers.get("allow-large") and ALLOW_LARGE_RE.match(headers["allow-large"]))
    if line_count > JAVA_LINE_CAP and not has_large_waiver:
        add_violation(
            violations,
            "FILE_TOO_LARGE",
            rel_posix,
            line_count,
            f"Java 파일 줄 수({line_count}줄)가 하드 상한({JAVA_LINE_CAP}줄)을 초과했습니다. "
            "클래스를 단일 책임 단위로 분리하거나 '@citelens-allow-large: ADR-NNN 사유'를 헤더에 명시하세요.",
        )

    code_lines = iter_code_lines(content, "java")
    feature = headers.get("feature", "")
    layer = headers.get("layer", "")

    # Infer feature/layer from path as fallback so structural checks run even if header is partial
    path_feat_match = re.search(r"backend/src/main/java/com/citelens/([a-z]+)/", rel_posix)
    effective_feature = feature or (path_feat_match.group(1) if path_feat_match else "")
    is_domain = layer == "domain" or "/domain/" in rel_posix
    is_application = layer == "application" or "/application/service/" in rel_posix
    is_port = layer in ("port-in", "port-out") or "/application/port/" in rel_posix
    is_adapter_in = layer == "adapter-in" or "/adapter/in/" in rel_posix
    is_adapter_out = layer == "adapter-out" or "/adapter/out/" in rel_posix

    # 1. Single top-level public type
    public_types: list[tuple[int, str]] = []
    for line_no, raw, code in code_lines:
        if code and not code[0].isspace():
            m = JAVA_PUBLIC_TYPE_RE.match(code)
            if m:
                public_types.append((line_no, m.group(1)))
    if len(public_types) > 1:
        names = ", ".join(name for _, name in public_types)
        add_violation(
            violations,
            "MULTIPLE_PUBLIC_TYPES",
            rel_posix,
            public_types[1][0],
            f"파일당 최상위 public 타입은 1개만 허용됩니다 (발견: {names}).",
        )
    primary_type = public_types[0][1] if public_types else Path(rel_posix).stem

    # 2. Imports: domain purity, hexagonal layer direction, cross-feature encapsulation
    for line_no, _raw, code in code_lines:
        m = JAVA_IMPORT_RE.match(code)
        if not m:
            continue
        imp = m.group(1)

        if is_domain:
            if any(imp.startswith(prefix) for prefix in DOMAIN_FORBIDDEN_IMPORT_PREFIXES):
                add_violation(
                    violations,
                    "DOMAIN_PURITY_VIOLATION",
                    rel_posix,
                    line_no,
                    f"domain 계층은 순수 Java만 허용됩니다. 금지된 import: '{imp}'",
                )

        if imp.startswith("com.citelens."):
            parts = imp.split(".")
            if len(parts) >= 4:
                target_feat = parts[2]
                rest = ".".join(parts[3:])

                if is_domain and (
                    rest.startswith("application.")
                    or rest.startswith("adapter.")
                    or rest.startswith("config.")
                ):
                    add_violation(
                        violations,
                        "LAYER_VIOLATION",
                        rel_posix,
                        line_no,
                        f"domain 계층에서 상위 계층 '{imp}'를 import할 수 없습니다.",
                    )
                elif (is_port or is_application) and rest.startswith("adapter."):
                    add_violation(
                        violations,
                        "LAYER_VIOLATION",
                        rel_posix,
                        line_no,
                        f"application/port 계층에서 adapter 계층 '{imp}'를 import할 수 없습니다.",
                    )
                elif is_adapter_in and (
                    rest.startswith("adapter.out.") or rest.startswith("application.service.")
                ):
                    add_violation(
                        violations,
                        "LAYER_VIOLATION",
                        rel_posix,
                        line_no,
                        f"adapter-in 계층은 port-in/domain만 의존해야 합니다. 금지된 import: '{imp}'",
                    )
                elif is_adapter_out and (
                    rest.startswith("adapter.in.") or rest.startswith("application.service.")
                ):
                    add_violation(
                        violations,
                        "LAYER_VIOLATION",
                        rel_posix,
                        line_no,
                        f"adapter-out 계층은 port-out/domain만 의존해야 합니다. 금지된 import: '{imp}'",
                    )

                if (
                    effective_feature
                    and effective_feature != "shared"
                    and target_feat != effective_feature
                    and target_feat != "shared"
                    and (
                        rest.startswith("adapter.")
                        or rest.startswith("application.service.")
                        or rest.startswith("application.port.out.")
                    )
                ):
                    add_violation(
                        violations,
                        "CROSS_FEATURE_VIOLATION",
                        rel_posix,
                        line_no,
                        f"타 Feature({target_feat}) 내부 구현 '{imp}' 직접 import 금지 "
                        "(domain.* 또는 application.port.in.*만 허용).",
                    )

    # 3. Forbidden OOP anti-patterns
    for line_no, raw, code in code_lines:
        if re.search(r"@Data\b", code):
            add_violation(
                violations,
                "FORBIDDEN_LOMBOK_DATA",
                rel_posix,
                line_no,
                "Lombok @Data 사용 금지. 불변 record 또는 명시적 생성자·도메인 메서드를 사용하세요.",
            )
        if re.search(r"@Setter\b", code):
            add_violation(
                violations,
                "FORBIDDEN_LOMBOK_SETTER",
                rel_posix,
                line_no,
                "Lombok @Setter 사용 금지. 상태 변경은 의도가 드러나는 도메인 메서드로 캡슐화하세요.",
            )
        if re.search(r"@Autowired\b", code) and "@citelens-allow-autowired:" not in raw:
            add_violation(
                violations,
                "FORBIDDEN_FIELD_AUTOWIRED",
                rel_posix,
                line_no,
                "@Autowired 필드 주입 금지. 생성자 주입(final 필드)만 사용하세요.",
            )
        if re.search(r"\bBeanUtils\.copyProperties\b", code):
            add_violation(
                violations,
                "FORBIDDEN_REFLECTION_COPY",
                rel_posix,
                line_no,
                "BeanUtils.copyProperties 리플렉션 복사 금지. 명시적 Mapper 메서드를 작성하세요.",
            )
        if (is_domain or is_adapter_in) and re.search(r"@Transactional\b", code):
            add_violation(
                violations,
                "FORBIDDEN_TRANSACTIONAL_LAYER",
                rel_posix,
                line_no,
                "@Transactional은 domain 및 adapter-in(Controller)에 둘 수 없습니다. application service에만 선언하세요.",
            )
        if is_domain or is_application:
            em = JAVA_EXTENDS_RE.search(code)
            if em:
                superclass = em.group(1)
                if (
                    not superclass.endswith("Exception")
                    and not superclass.endswith("Error")
                    and not re.search(r"@citelens-allow-extends:\s*ADR-\d{3}", raw)
                ):
                    add_violation(
                        violations,
                        "FORBIDDEN_INHERITANCE",
                        rel_posix,
                        line_no,
                        f"domain/application 계층 클래스 상속('extends {superclass}') 금지. "
                        "합성(Composition) 및 interface/Strategy/sealed interface를 사용하세요.",
                    )

    # 4. 1-UseCase-1-Handler check for application/service
    if (
        is_application
        and "/application/service/" in rel_posix
        and not re.search(r"@citelens-allow-multi-method:\s*ADR-\d{3}", content)
    ):
        pub_methods = count_java_service_public_methods(code_lines, primary_type)
        if len(pub_methods) > 1:
            detail = ", ".join(f"{name}(L{ln})" for ln, name in pub_methods)
            add_violation(
                violations,
                "MULTI_METHOD_SERVICE",
                rel_posix,
                pub_methods[1][0],
                f"1-UseCase-1-Handler 위반: Application Service 공개 메서드는 1개만 허용됩니다 (발견: {detail}).",
            )

    # 5. Runtime safety guards: unsafe Redis lock delete & @Transactional DataAccessException/SQLException catch
    file_name = Path(rel_posix).name
    is_lock_file = "Lock" in file_name
    is_cache_adapter = file_name.endswith("CacheAdapter.java")
    method_decl_re = re.compile(
        r"^\s*(?:(?:public|private|protected|static|final|synchronized|default)\s+)*"
        r"(?:<[^>]+>\s+)?"
        r"[A-Za-z_][\w<>,\s\[\]?]*?\s+"
        r"([a-zA-Z_]\w*)\s*\("
    )
    depth = 0
    class_transactional = False
    pending_tx = False
    in_tx_method = False
    tx_start_depth = 1
    in_lock_method = False
    lock_start_depth = 1
    pending_lock_method = False

    for line_no, raw, code in code_lines:
        if depth == 0 and re.search(r"@Transactional\b", code):
            class_transactional = True
        if depth == 1:
            if re.search(r"@Transactional\b", code):
                pending_tx = True
            mm = method_decl_re.match(code)
            if mm and mm.group(1) not in ("if", "for", "while", "switch", "catch"):
                if "lock" in mm.group(1).lower():
                    pending_lock_method = True
            if "{" in code:
                if class_transactional or pending_tx:
                    in_tx_method = True
                    tx_start_depth = 1
                pending_tx = False
                if pending_lock_method:
                    in_lock_method = True
                    lock_start_depth = 1
                pending_lock_method = False
            elif ";" in code:
                pending_tx = False
                pending_lock_method = False

        if (
            in_tx_method
            and re.search(r"\bcatch\s*\([^)]*\b(?:DataAccessException|SQLException)\b", code)
            and "@citelens-allow-tx-catch:" not in raw
        ):
            add_violation(
                violations,
                "TRANSACTIONAL_DATA_ACCESS_CATCH",
                rel_posix,
                line_no,
                "@Transactional 블록 내 DataAccessException/SQLException catch 금지: "
                "PostgreSQL 트랜잭션이 ABORTED(25P02) 상태가 됩니다. "
                "TransactionTemplate으로 롤백 경계를 분리하거나 SAVEPOINT를 사용하세요.",
            )

        if (
            re.search(r"\bredisTemplate\s*\.\s*delete\s*\(", code)
            and "@citelens-allow-redis-delete:" not in raw
            and (is_lock_file or (is_cache_adapter and (in_lock_method or "lock" in raw.lower())))
        ):
            add_violation(
                violations,
                "UNSAFE_REDIS_LOCK_DELETE",
                rel_posix,
                line_no,
                "Redis 락 키에 redisTemplate.delete(...) 직접 호출 금지: "
                "UUID 소유자 토큰 + Lua GET/DEL 원자 스크립트를 사용하세요.",
            )

        depth += code.count("{") - code.count("}")
        if in_tx_method and depth <= tx_start_depth:
            in_tx_method = False
        if in_lock_method and depth <= lock_start_depth:
            in_lock_method = False


def extract_ts_import_specifiers(content: str) -> list[tuple[int, str]]:
    """Extract (1-based line_no, specifier) ignoring block/line comments."""
    cleaned_lines = [code for _, _, code in iter_code_lines(content, "ts")]
    # Wait: strip_comments_and_strings removes string literals! Re-parse keeping quotes but removing comments.
    raw_no_comments: list[str] = []
    in_block = False
    for raw in content.splitlines():
        out: list[str] = []
        i = 0
        n = len(raw)
        in_quote: str | None = None
        while i < n:
            ch = raw[i]
            nxt = raw[i + 1] if i + 1 < n else ""
            if in_block:
                if ch == "*" and nxt == "/":
                    in_block = False
                    i += 2
                else:
                    i += 1
                continue
            if in_quote:
                out.append(ch)
                if ch == "\\" and i + 1 < n:
                    out.append(raw[i + 1])
                    i += 2
                    continue
                if ch == in_quote:
                    in_quote = None
                i += 1
                continue
            if ch == "/" and nxt == "/":
                break
            if ch == "/" and nxt == "*":
                in_block = True
                i += 2
                continue
            if ch in ('"', "'", "`"):
                in_quote = ch
            out.append(ch)
            i += 1
        raw_no_comments.append("".join(out))
    _ = cleaned_lines
    joined = "\n".join(raw_no_comments)
    specs: list[tuple[int, str]] = []
    for m in TS_IMPORT_FROM_RE.finditer(joined):
        line_no = joined.count("\n", 0, m.start()) + 1
        specs.append((line_no, m.group(1)))
    return specs


def resolve_ts_virtual_path(rel_posix: str, spec: str) -> str:
    if spec.startswith("@/"):
        return "frontend/src/" + spec[2:]
    if spec.startswith("."):
        base_parts = rel_posix.split("/")[:-1]
        for part in spec.split("/"):
            if part in ("", "."):
                continue
            if part == "..":
                if base_parts:
                    base_parts.pop()
            else:
                base_parts.append(part)
        return "/".join(base_parts)
    return spec


def validate_ts(
    rel_posix: str,
    content: str,
    headers: dict[str, str],
    violations: list[dict[str, Any]],
) -> None:
    lines = content.splitlines()
    line_count = len(lines)
    has_large_waiver = bool(headers.get("allow-large") and ALLOW_LARGE_RE.match(headers["allow-large"]))
    if line_count > TS_LINE_CAP and not has_large_waiver:
        add_violation(
            violations,
            "FILE_TOO_LARGE",
            rel_posix,
            line_count,
            f"TypeScript/TSX 파일 줄 수({line_count}줄)가 하드 상한({TS_LINE_CAP}줄)을 초과했습니다. "
            "컴포넌트/훅을 분리하거나 '@citelens-allow-large: ADR-NNN 사유'를 헤더에 명시하세요.",
        )

    code_lines = iter_code_lines(content, "ts")
    layer = headers.get("layer", "")
    path_feat_match = re.search(r"frontend/src/features/([a-z]+)/", rel_posix)
    effective_feature = headers.get("feature") or (path_feat_match.group(1) if path_feat_match else "")
    is_model = layer == "model" or "/model/" in rel_posix
    is_api = layer == "api" or "/api/" in rel_posix
    is_components = layer == "components" or "/components/" in rel_posix

    # 1. Zero `any` and no direct fetch/axios inside components
    for line_no, raw, code in code_lines:
        if TS_ANY_RE.search(code) and "@citelens-allow-any:" not in raw:
            add_violation(
                violations,
                "FORBIDDEN_TS_ANY",
                rel_posix,
                line_no,
                "TypeScript 'any' 사용 금지. 명시적 타입 또는 unknown + 타입 가드를 사용하세요.",
            )
        if is_components:
            if TS_FETCH_RE.search(code) or TS_AXIOS_RE.search(code):
                add_violation(
                    violations,
                    "COMPONENT_DIRECT_HTTP",
                    rel_posix,
                    line_no,
                    "React components 계층에서 fetch/axios 직접 호출 금지. api/ 및 hooks/ 계층으로 분리하세요.",
                )

    # 2. Frontend layer isolation & cross-feature encapsulation
    for line_no, spec in extract_ts_import_specifiers(content):
        resolved = resolve_ts_virtual_path(rel_posix, spec)
        if is_model and re.search(r"(?:^|/)(components|hooks|api)(?:/|$)", resolved):
            add_violation(
                violations,
                "FRONTEND_LAYER_VIOLATION",
                rel_posix,
                line_no,
                f"model 계층에서 상위 계층('{spec}') import 금지.",
            )
        elif is_api and re.search(r"(?:^|/)(components|hooks)(?:/|$)", resolved):
            add_violation(
                violations,
                "FRONTEND_LAYER_VIOLATION",
                rel_posix,
                line_no,
                f"api 계층에서 상위 계층('{spec}') import 금지.",
            )
        cross_match = re.search(r"features/([a-z]+)/(components|api)(?:/|$)", resolved)
        if (
            effective_feature
            and effective_feature != "shared"
            and cross_match
            and cross_match.group(1) != effective_feature
            and cross_match.group(1) != "shared"
        ):
            add_violation(
                violations,
                "CROSS_FEATURE_VIOLATION",
                rel_posix,
                line_no,
                f"타 Feature({cross_match.group(1)})의 '{cross_match.group(2)}' 직접 import 금지 "
                "(model/ 또는 공개 hooks/만 허용).",
            )


def validate_file_content(rel_path: str, content: str) -> list[dict[str, Any]]:
    rel_posix = normalize_rel_path(rel_path)
    lang = classify_production_file(rel_posix)
    if lang is None:
        return []
    violations: list[dict[str, Any]] = []
    headers = parse_header(content)
    validate_header(rel_posix, lang, headers, violations)
    if lang == "java":
        validate_java(rel_posix, content, headers, violations)
    elif lang == "ts":
        validate_ts(rel_posix, content, headers, violations)
    return violations


def parse_doc_frontmatter_file(doc_path: Path) -> str | None:
    try:
        text = doc_path.read_text(encoding="utf-8")
    except OSError:
        return None
    if not text.startswith("---"):
        return None
    parts = text.split("---", 2)
    if len(parts) < 3:
        return None
    for line in parts[1].splitlines():
        m = re.match(r"^\s*file\s*:\s*['\"]?([^'\"\n]+?)['\"]?\s*$", line)
        if m:
            return normalize_rel_path(m.group(1))
    return None


def iter_production_files(repo_root: Path) -> list[Path]:
    found: list[Path] = []
    search_roots = (
        repo_root / "backend" / "src" / "main" / "java",
        repo_root / "backend" / "src" / "main" / "resources" / "db" / "migration",
        repo_root / "frontend" / "src",
    )
    for root in search_roots:
        if not root.is_dir():
            continue
        for candidate in sorted(root.rglob("*")):
            if not candidate.is_file():
                continue
            rel = candidate.relative_to(repo_root).as_posix()
            if classify_production_file(rel) is not None:
                found.append(candidate)
    return found


def validate_workspace(
    repo_root: Path,
    check_index: bool = True,
    only_files: list[str] | None = None,
) -> dict[str, Any]:
    repo_root = repo_root.resolve()
    violations: list[dict[str, Any]] = []
    prod_files = iter_production_files(repo_root)
    only_set = {normalize_rel_path(f) for f in only_files} if only_files else None

    seen_ids: dict[str, str] = {}
    for file_path in prod_files:
        rel_posix = file_path.relative_to(repo_root).as_posix()
        try:
            content = file_path.read_text(encoding="utf-8")
        except OSError as exc:
            add_violation(violations, "READ_ERROR", rel_posix, 1, str(exc))
            continue

        if only_set is None or rel_posix in only_set:
            violations.extend(validate_file_content(rel_posix, content))

        headers = parse_header(content)
        comp_id = headers.get("id")
        if comp_id:
            if comp_id in seen_ids:
                add_violation(
                    violations,
                    "DUPLICATE_COMPONENT_ID",
                    rel_posix,
                    1,
                    f"중복 @citelens-id '{comp_id}' (기존 파일: {seen_ids[comp_id]})",
                )
            else:
                seen_ids[comp_id] = rel_posix

        doc_rel = headers.get("doc")
        if doc_rel:
            doc_abs = repo_root / normalize_rel_path(doc_rel)
            if not doc_abs.is_file():
                add_violation(
                    violations,
                    "MISSING_CODE_DOC",
                    rel_posix,
                    1,
                    f"연결된 코드 문서 카드가 없습니다: '{normalize_rel_path(doc_rel)}'",
                )

    # Orphan doc card check
    modules_dir = repo_root / "docs" / "code-map" / "modules"
    if modules_dir.is_dir():
        for doc_file in sorted(modules_dir.rglob("CL-*.md")):
            doc_rel = doc_file.relative_to(repo_root).as_posix()
            referenced_file = parse_doc_frontmatter_file(doc_file)
            if not referenced_file:
                add_violation(
                    violations,
                    "INVALID_CODE_DOC_FRONTMATTER",
                    doc_rel,
                    1,
                    "코드 문서 카드 YAML frontmatter에 'file:' 항목이 없습니다.",
                )
            elif not (repo_root / referenced_file).is_file():
                add_violation(
                    violations,
                    "ORPHAN_CODE_DOC",
                    doc_rel,
                    1,
                    f"고아 코드 문서 카드: 참조하는 소스 파일이 존재하지 않습니다 ('{referenced_file}').",
                )

    # Cross-file dependency & index drift checks via shared index_codebase logic
    script_dir = Path(__file__).resolve().parent
    if str(script_dir) not in sys.path:
        sys.path.insert(0, str(script_dir))
    import index_codebase  # noqa: E402

    index_data = index_codebase.build_index(repo_root)
    nodes: dict[str, dict[str, Any]] = index_data["nodes"]

    for comp_id, node in sorted(nodes.items()):
        rel_posix = node["file"]
        if only_set is not None and rel_posix not in only_set:
            continue
        declared = set(node["declared_depends_on"])
        imported = set(node["imported_depends_on"])
        for target_id in sorted(imported - declared):
            add_violation(
                violations,
                "UNDECLARED_DEPENDENCY",
                rel_posix,
                1,
                f"실제 코드 import 대상 '{target_id}'가 @citelens-depends-on 헤더에 선언되지 않았습니다.",
            )
        for target_id in sorted(declared):
            if target_id not in nodes:
                add_violation(
                    violations,
                    "DANGLING_DEPENDENCY",
                    rel_posix,
                    1,
                    f"@citelens-depends-on에 선언된 '{target_id}' 컴포넌트를 찾을 수 없습니다.",
                )

    if check_index:
        drifts = index_codebase.find_drifts(repo_root, index_data=index_data)
        for drift in drifts:
            code = "STALE_DOC_AUTO_INDEX" if drift.startswith("docs/code-map/modules/") else "STALE_INDEX"
            add_violation(
                violations,
                code,
                drift,
                1,
                f"자동 생성 인덱스/문서가 최신 코드와 불일치합니다 ('{drift}'). "
                "'python3 .agents/skills/agent-coding-workflow/scripts/index_codebase.py --sync'를 실행하세요.",
            )

    return {
        "ok": len(violations) == 0,
        "productionFileCount": len(prod_files),
        "componentCount": len(nodes),
        "violationCount": len(violations),
        "violations": violations,
    }


def format_report(result: dict[str, Any]) -> str:
    if result["ok"]:
        return (
            f"[OK] CiteLens 코드 규칙·문서·인덱스 검증 통과 "
            f"(프로덕션 파일 {result['productionFileCount']}개, 등록 컴포넌트 {result['componentCount']}개)"
        )
    lines = [
        f"[FAIL] CiteLens 규칙 위반 {result['violationCount']}건 "
        f"(프로덕션 파일 {result['productionFileCount']}개, 등록 컴포넌트 {result['componentCount']}개):"
    ]
    for idx, v in enumerate(result["violations"], start=1):
        lines.append(f"  {idx}. [{v['code']}] {v['file']}:{v['line']} — {v['message']}")
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate CiteLens OOP, architecture, doc, and index rules.")
    parser.add_argument("--repo-root", default=None, help="프로젝트 루트 경로 (생략 시 자동 계산)")
    parser.add_argument("--strict", action="store_true", help="엄격 검증 모드 (기본값과 동일하게 모든 위반 시 종료 코드 1)")
    parser.add_argument("--no-index-check", action="store_true", help="INDEX.json/AUTO-INDEX 동기화 검사 생략")
    parser.add_argument("--json", action="store_true", help="JSON 형식으로 출력")
    parser.add_argument("--files", nargs="*", help="특정 파일들만 개별 규칙 검사 (교차 문서/인덱스 검증은 유지)")
    args = parser.parse_args()

    _ = args.strict
    repo_root = (
        Path(args.repo_root).resolve()
        if args.repo_root
        else Path(__file__).resolve().parents[4]
    )
    result = validate_workspace(
        repo_root=repo_root,
        check_index=not args.no_index_check,
        only_files=args.files,
    )
    if args.json:
        print(json.dumps(result, ensure_ascii=False, indent=2))
    else:
        print(format_report(result))
    return 0 if result["ok"] else 1


if __name__ == "__main__":
    raise SystemExit(main())
