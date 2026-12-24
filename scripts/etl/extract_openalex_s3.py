#!/usr/bin/env python3
"""CiteLens OpenAlex S3 Parquet ETL extractor (FR-104, NFR-08).

Uses standalone DuckDB CLI with anonymous HTTPS httpfs access to extract
projected columns from OpenAlex public Parquet shards (avoiding the REST API
$1/day budget cap and 1 RPS rate limits) and emits PostgreSQL COPY-ready CSVs.
"""

from __future__ import annotations

import argparse
import csv
import gzip
import json
import math
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.request
from typing import Any

MANIFEST_URL = "https://openalex.s3.amazonaws.com/data/parquet/works/manifest.json"
S3_HTTP_PREFIX = "https://openalex.s3.amazonaws.com/"
ARXIV_DOI_RE = re.compile(r"^10\.48550/arxiv\.([0-9a-zA-Z._-]+?)(?:v(\d+))?$", re.IGNORECASE)
REPO_URL_RE = re.compile(r"https?://(?:github\.com|huggingface\.co)/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")

TOP_CONF_HINTS = (
    "neurips", "neural information processing", "icml", "iclr", "cvpr", "iccv", "eccv",
    "acl", "emnlp", "naacl", "sigmod", "vldb", "osdi", "sosp", "kdd", "www", "sigir",
    "aaai", "ijcai", "sc", "asplos", "isca", "nsdi", "eurosys",
)
TOP_JOURNAL_HINTS = (
    "nature", "science", "lancet", "nejm", "new england journal", "jama", "cell",
    "tpami", "pattern analysis and machine intelligence", "jmlr", "journal of machine learning research",
    "tacl", "transactions of the association for computational linguistics", "tods", "communications of the acm",
)
BIOMED_FIELDS = (
    "medicine", "biochemistry", "genetics", "molecular biology", "immunology",
    "neuroscience", "pharmacology", "nursing", "health professions", "dentistry",
    "veterinary", "microbiology",
)
CS_AI_FIELDS = ("computer science", "mathematics", "engineering", "decision sciences")
MAX_ABSTRACT_LEN = 4000
MAX_AUTHORS_PER_PAPER = 8
MAX_REFS_PER_PAPER = 80


def find_duckdb_bin(explicit: str | None) -> str:
    if explicit:
        return explicit
    repo_root = Path(__file__).resolve().parents[2]
    local_bin = repo_root / ".venv-etl" / "bin" / "duckdb"
    if local_bin.is_file():
        return str(local_bin)
    on_path = shutil.which("duckdb")
    if on_path:
        return on_path
    raise RuntimeError("DuckDB CLI not found. Run scripts/etl/setup_etl_env.sh first.")


def short_openalex_id(raw: str | None) -> str | None:
    if not raw:
        return None
    val = raw.strip()
    if val.startswith("https://openalex.org/"):
        val = val[len("https://openalex.org/"):]
    return val if val else None


def normalize_doi_and_arxiv(raw_doi: str | None) -> tuple[str | None, str | None, int | None]:
    if not raw_doi:
        return None, None, None
    cleaned = raw_doi.strip()
    for prefix in ("https://doi.org/", "http://doi.org/", "https://dx.doi.org/", "doi:"):
        if cleaned.lower().startswith(prefix):
            cleaned = cleaned[len(prefix):]
    cleaned = cleaned.strip().lower()
    if not cleaned:
        return None, None, None
    m = ARXIV_DOI_RE.match(cleaned)
    if m:
        arxiv_id = m.group(1)
        version = int(m.group(2)) if m.group(2) else None
        return None, arxiv_id, version
    return cleaned[:200], None, None


def reconstruct_abstract(inv_json: str | None) -> str | None:
    if not inv_json:
        return None
    try:
        mapping = json.loads(inv_json)
    except (json.JSONDecodeError, TypeError):
        return None
    if not isinstance(mapping, dict) or not mapping:
        return None
    positions: list[tuple[int, str]] = []
    for word, idxs in mapping.items():
        if not isinstance(idxs, list):
            continue
        for idx in idxs:
            if isinstance(idx, int) and 0 <= idx <= 2000:
                positions.append((idx, str(word)))
    if not positions:
        return None
    positions.sort(key=lambda item: item[0])
    text = " ".join(w for _, w in positions).replace("\x00", "").strip()
    return text[:MAX_ABSTRACT_LEN] if text else None


def pg_array_literal(values: list[str]) -> str:
    if not values:
        return "{}"
    escaped = []
    for val in values:
        clean = val.replace("\x00", "").replace("\\", "\\\\").replace('"', '\\"')
        escaped.append(f'"{clean}"')
    return "{" + ",".join(escaped) + "}"


def classify_domain_profile(primary_field: str | None, primary_subfield: str | None, topic_name: str | None) -> str:
    combined = " ".join(filter(None, [primary_field, primary_subfield, topic_name])).lower()
    if any(k in combined for k in BIOMED_FIELDS):
        return "BIOMED_HEALTH"
    if any(k in combined for k in CS_AI_FIELDS) or "artificial intelligence" in combined or "machine learning" in combined:
        return "CS_AI"
    return "GENERAL"


def classify_venue_tier(venue_raw: str | None, source_type: str | None, is_core: bool, is_doaj: bool) -> str:
    if not venue_raw:
        return "PREPRINT_ONLY" if (source_type or "").lower() == "repository" else "OTHER_VENUE"
    lower = venue_raw.lower()
    stype = (source_type or "").lower()
    if stype == "repository" or "arxiv" in lower or "biorxiv" in lower or "medrxiv" in lower:
        return "PREPRINT_ONLY"
    if stype == "conference" and (is_core or any(h in lower for h in TOP_CONF_HINTS)):
        return "TOP_CONF"
    if stype == "journal" and (any(h in lower for h in TOP_JOURNAL_HINTS) or (is_doaj and "ieee" in lower)):
        return "TOP_JOURNAL"
    return "OTHER_VENUE"


def classify_document_type(oa_type: str | None, venue_raw: str | None, source_type: str | None, is_paratext: bool) -> str:
    if is_paratext:
        return "EXCLUDED_NOISE"
    t = (oa_type or "").lower()
    if t in ("paratext", "erratum", "retraction", "editorial", "front-matter"):
        return "EXCLUDED_NOISE"
    v_lower = (venue_raw or "").lower()
    if "workshop" in v_lower:
        return "WORKSHOP"
    if t in ("review", "survey"):
        return "SURVEY_REVIEW"
    if t == "preprint" or (source_type or "").lower() == "repository":
        return "PREPRINT"
    if (source_type or "").lower() == "conference" or t == "proceedings-article":
        return "CONFERENCE_MAIN"
    return "RESEARCH_ARTICLE"


def evaluate_trust_and_location(row: dict[str, Any]) -> tuple[str, str, str | None, str | None, bool, bool, str | None, str | None, dict[str, Any]]:
    locations = row.get("locations") or []
    primary = row.get("primary_location") or {}
    candidates = [loc for loc in ([primary] + list(locations)) if isinstance(loc, dict)]

    best_venue: str | None = None
    best_source_type: str | None = None
    has_published_or_accepted = False
    has_doaj = False
    has_core = False
    oa_pdf_url: str | None = None
    oa_license: str | None = None

    for loc in candidates:
        src = loc.get("source") if isinstance(loc.get("source"), dict) else {}
        stype = (src.get("type") or "").lower()
        ver = (loc.get("version") or "").lower()
        accepted_or_pub = bool(loc.get("is_published")) or bool(loc.get("is_accepted")) or ver in (
            "publishedversion", "acceptedversion"
        )
        if stype in ("journal", "conference") and accepted_or_pub:
            has_published_or_accepted = True
            if not best_venue and src.get("display_name"):
                best_venue = str(src["display_name"])[:300]
                best_source_type = stype
        if src.get("is_in_doaj"):
            has_doaj = True
        if src.get("is_core"):
            has_core = True
        if not oa_pdf_url and loc.get("is_oa") and loc.get("pdf_url"):
            oa_pdf_url = str(loc["pdf_url"])[:1000]
            oa_license = str(loc.get("license") or loc.get("license_id") or "")[:100] or None

    if not best_venue and isinstance(primary, dict):
        psrc = primary.get("source") if isinstance(primary.get("source"), dict) else {}
        best_venue = str(psrc["display_name"])[:300] if psrc.get("display_name") else None
        best_source_type = (psrc.get("type") or "").lower() or None

    doc_type = classify_document_type(row.get("type"), best_venue, best_source_type, bool(row.get("is_paratext")))
    if doc_type == "EXCLUDED_NOISE":
        status = "EXCLUDED_NOISE"
    elif bool(row.get("is_retracted")):
        status = "RETRACTED"
    elif has_published_or_accepted and (has_core or has_doaj or classify_venue_tier(best_venue, best_source_type, has_core, has_doaj) in ("TOP_CONF", "TOP_JOURNAL")):
        status = "VERIFIED_HIGH"
    elif has_published_or_accepted:
        status = "PEER_REVIEWED"
    else:
        status = "PREPRINT"

    oa_info = row.get("open_access") if isinstance(row.get("open_access"), dict) else {}
    is_oa = bool(oa_info.get("is_oa")) or bool(oa_pdf_url)
    trust_signals = {
        "source": "OPENALEX_S3_PARQUET",
        "hasPublishedOrAccepted": has_published_or_accepted,
        "isInDoaj": has_doaj,
        "isCore": has_core,
        "isRetracted": bool(row.get("is_retracted")),
    }
    return status, doc_type, best_venue, best_source_type, has_core, has_doaj, oa_pdf_url, oa_license, {
        "is_oa": is_oa,
        "trust_signals": trust_signals,
    }


def compute_acceleration(counts_by_year: list[dict[str, Any]] | None, pub_year: int | None) -> str:
    if not counts_by_year:
        return "0.000"
    by_year: dict[int, int] = {}
    for entry in counts_by_year:
        if isinstance(entry, dict) and entry.get("year") is not None:
            by_year[int(entry["year"])] = int(entry.get("cited_by_count") or 0)
    if not by_year:
        return "0.000"
    latest_year = max(by_year.keys())
    recent = by_year.get(latest_year, 0)
    prev = by_year.get(latest_year - 1, 0)
    active_months = 12 if (pub_year is None or pub_year < latest_year) else 6
    accel = ((recent + 1.0) / active_months) - ((prev + 1.0) / 12.0)
    return f"{max(-9999.0, min(9999.0, accel)):.3f}"


def compute_edge_score(cited_by_count: int) -> str:
    score = 0.25 + min(0.75, math.log1p(max(0, cited_by_count)) / 12.0)
    return f"{score:.4f}"


def open_text_auto(path: Path):
    if path.suffix == ".gz":
        return gzip.open(path, "rt", encoding="utf-8", errors="replace")
    return path.open("rt", encoding="utf-8", errors="replace")


def load_redirects(path: Path | None) -> dict[str, tuple[str, str]]:
    if not path:
        return {}
    raw_map: dict[str, tuple[str, str]] = {}
    with open_text_auto(path) as fh:
        reader = csv.DictReader(fh)
        for rec in reader:
            old_id = short_openalex_id(rec.get("id") or rec.get("old_id") or rec.get("work_id"))
            new_id = short_openalex_id(rec.get("merge_into_id") or rec.get("canonical_id") or rec.get("canonical_openalex_id"))
            merged_date = (rec.get("merge_date") or rec.get("merged_date") or "").strip()
            if old_id and new_id and old_id != new_id:
                raw_map[old_id] = (new_id, merged_date)
    resolved: dict[str, tuple[str, str]] = {}
    for old_id, (target, mdate) in raw_map.items():
        seen = {old_id}
        curr = target
        while curr in raw_map and curr not in seen:
            seen.add(curr)
            curr = raw_map[curr][0]
        if curr != old_id:
            resolved[old_id] = (curr, mdate)
    return resolved


def load_deleted_ids(path: Path | None) -> dict[str, str]:
    if not path:
        return {}
    deleted: dict[str, str] = {}
    with open_text_auto(path) as fh:
        reader = csv.DictReader(fh)
        for rec in reader:
            wid = short_openalex_id(rec.get("work_id") or rec.get("id"))
            ddate = (rec.get("deleted_date") or "").strip()
            if wid:
                deleted[wid] = ddate
    return deleted


def resolve_shard_urls(args: argparse.Namespace) -> tuple[list[str], str]:
    if args.input_parquet:
        return [str(Path(p).resolve()) for p in args.input_parquet], "local-fixture"
    req = urllib.request.Request(MANIFEST_URL, headers={"User-Agent": "CiteLens-ETL/0.1"})
    with urllib.request.urlopen(req, timeout=30) as resp:
        manifest = json.loads(resp.read().decode("utf-8"))
    snapshot_date = str(manifest.get("date", "unknown"))
    files = list(manifest.get("files", []))
    # Select shards from latest partition first; 'head' yields heavily-cited canonical works, 'tail' yields newest records.
    if args.partition_date:
        files = [f for f in files if f"updated_date={args.partition_date}" in f.get("url", "")]
    else:
        latest_partition = max((f.get("url", "").split("/")[-2] for f in files if "updated_date=" in f.get("url", "")), default="")
        if latest_partition:
            files = [f for f in files if latest_partition in f.get("url", "")]
    files.sort(key=lambda f: f.get("url", ""), reverse=(args.shard_order == "tail"))
    selected: list[str] = []
    accum_records = 0
    target_raw = int(args.target_papers * (3.0 if args.min_citations > 0 else 1.4)) + 2000
    for f in files:
        url = str(f["url"])
        if url.startswith("s3://openalex/"):
            url = S3_HTTP_PREFIX + url[len("s3://openalex/"):]
        selected.append(url)
        accum_records += int((f.get("meta") or {}).get("record_count") or 0)
        if len(selected) >= args.max_shards or (args.min_citations == 0 and accum_records >= target_raw):
            break
    return selected, snapshot_date


def _build_domain_sql_filter(domain_filter: str | None) -> str:
    if not domain_filter:
        return ""
    tokens = {t.strip().upper() for t in domain_filter.split(",") if t.strip()}
    if not tokens or tokens == {"CS_AI", "BIOMED_HEALTH", "GENERAL"}:
        return ""
    clauses: list[str] = []
    if "CS_AI" in tokens:
        kw = " OR ".join(f"lower(coalesce(primary_topic.field.display_name, '')) LIKE '%{k}%'" for k in CS_AI_FIELDS)
        clauses.append(f"({kw} OR lower(coalesce(primary_topic.display_name, '')) LIKE '%artificial intelligence%' OR lower(coalesce(primary_topic.display_name, '')) LIKE '%machine learning%')")
    if "BIOMED_HEALTH" in tokens:
        kw = " OR ".join(f"lower(coalesce(primary_topic.field.display_name, '')) LIKE '%{k}%'" for k in BIOMED_FIELDS)
        clauses.append(f"({kw})")
    return f"AND ({' OR '.join(clauses)})" if clauses else ""


def run_duckdb_export(
    duckdb_bin: str,
    sources: list[str],
    out_jsonl: Path,
    limit: int,
    mode: str,
    local_only: bool,
    min_citations: int,
    skip_abstract: bool,
    max_refs: int = MAX_REFS_PER_PAPER,
    order_by_citations: bool = False,
    duckdb_domain_filter: str | None = None,
) -> None:
    quoted_sources = ", ".join("'" + s.replace("'", "''") + "'" for s in sources)
    load_ext = "" if local_only else "INSTALL httpfs; LOAD httpfs; SET enable_progress_bar=false;\n"
    cit_filter = f"AND coalesce(cited_by_count, 0) >= {max(0, min_citations)}" if min_citations > 0 else ""
    dom_filter = _build_domain_sql_filter(duckdb_domain_filter)
    order_clause = "ORDER BY coalesce(cited_by_count, 0) DESC" if order_by_citations else ""
    abs_col = "NULL::VARCHAR AS abstract_inverted_index" if skip_abstract else "abstract_inverted_index"
    refs_col = "coalesce(referenced_works, [])" if max_refs <= 0 else f"coalesce(referenced_works, [])[1:{max_refs}]"
    union_flag = "" if local_only else ", union_by_name=true"
    if mode == "metrics-only":
        query = f"""
        {load_ext}
        COPY (
            SELECT
                id,
                coalesce(cited_by_count, 0) AS cited_by_count,
                fwci,
                cited_by_percentile_year.max AS cited_by_percentile,
                CAST(updated_date AS VARCHAR) AS updated_date
            FROM read_parquet([{quoted_sources}]{union_flag})
            WHERE id IS NOT NULL
              AND coalesce(is_paratext, false) = false
              AND coalesce(type, '') NOT IN ('paratext', 'erratum')
              {cit_filter}
            {order_clause}
            LIMIT {limit}
        ) TO '{out_jsonl.as_posix()}' (FORMAT JSON, ARRAY false);
        """
    else:
        query = f"""
        {load_ext}
        COPY (
            SELECT
                id,
                doi,
                title,
                CAST(publication_date AS VARCHAR) AS publication_date,
                publication_year,
                type,
                is_paratext,
                is_retracted,
                cited_by_count,
                fwci,
                cited_by_percentile_year.max AS cited_by_percentile,
                CASE WHEN open_access IS NULL THEN NULL ELSE {{'is_oa': open_access.is_oa}} END AS open_access,
                CASE WHEN primary_location IS NULL THEN NULL ELSE {{
                    'is_oa': primary_location.is_oa,
                    'is_published': primary_location.is_published,
                    'is_accepted': primary_location.is_accepted,
                    'version': primary_location."version",
                    'pdf_url': primary_location.pdf_url,
                    'license': primary_location.license,
                    'license_id': primary_location.license_id,
                    'source': CASE WHEN primary_location.source IS NULL THEN NULL ELSE {{
                        'display_name': primary_location.source.display_name,
                        'type': primary_location.source."type",
                        'is_in_doaj': primary_location.source.is_in_doaj,
                        'is_core': primary_location.source.is_core
                    }} END
                }} END AS primary_location,
                list_transform(coalesce(locations, [])[1:8], lambda l: {{
                    'is_oa': l.is_oa,
                    'is_published': l.is_published,
                    'is_accepted': l.is_accepted,
                    'version': l."version",
                    'pdf_url': l.pdf_url,
                    'license': l.license,
                    'license_id': l.license_id,
                    'source': CASE WHEN l.source IS NULL THEN NULL ELSE {{
                        'display_name': l.source.display_name,
                        'type': l.source."type",
                        'is_in_doaj': l.source.is_in_doaj,
                        'is_core': l.source.is_core
                    }} END
                }}) AS locations,
                CASE WHEN primary_topic IS NULL THEN NULL ELSE {{
                    'display_name': primary_topic.display_name,
                    'field': {{'display_name': primary_topic.field.display_name}},
                    'subfield': {{'display_name': primary_topic.subfield.display_name}}
                }} END AS primary_topic,
                list_transform(coalesce(topics, [])[1:8], lambda t: {{'display_name': t.display_name}}) AS topics,
                list_transform(coalesce(authorships, [])[1:{MAX_AUTHORS_PER_PAPER}], lambda a: {{
                    'is_corresponding': a.is_corresponding,
                    'author': {{
                        'id': a.author.id,
                        'display_name': a.author.display_name,
                        'orcid': a.author.orcid
                    }}
                }}) AS authorships,
                {refs_col} AS referenced_works,
                counts_by_year,
                {abs_col},
                CAST(updated_date AS VARCHAR) AS updated_date
            FROM read_parquet([{quoted_sources}]{union_flag})
            WHERE id IS NOT NULL
              AND title IS NOT NULL
              AND length(trim(title)) >= 3
              AND coalesce(is_paratext, false) = false
              AND coalesce(type, '') NOT IN ('paratext', 'erratum')
              {cit_filter}
              {dom_filter}
            {order_clause}
            LIMIT {limit}
        ) TO '{out_jsonl.as_posix()}' (FORMAT JSON, ARRAY false);
        """
    env = {k: v for k, v in os.environ.items() if not k.startswith("AWS_")}
    proc = subprocess.run([duckdb_bin, "-c", query], env=env, capture_output=True, text=True)
    if proc.returncode != 0:
        raise RuntimeError(f"DuckDB export failed (exit {proc.returncode}): {proc.stderr[-1500:]}")


def write_metrics_outputs(raw_jsonl: Path, out_dir: Path, redirects: dict[str, tuple[str, str]], deleted: dict[str, str]) -> dict[str, Any]:
    metrics_path = out_dir / "metrics.csv"
    seen: set[str] = set()
    rows = 0
    max_date = ""
    with raw_jsonl.open("rt", encoding="utf-8") as src, metrics_path.open("wt", encoding="utf-8", newline="") as dst:
        writer = csv.writer(dst)
        writer.writerow(["openalex_id", "citation_count", "fwci", "cited_by_percentile", "openalex_updated_date"])
        for line in src:
            if not line.strip():
                continue
            rec = json.loads(line)
            oid = short_openalex_id(rec.get("id"))
            if not oid:
                continue
            if oid in redirects:
                oid = redirects[oid][0]
            if oid in deleted or oid in seen:
                continue
            seen.add(oid)
            udate = rec.get("updated_date") or ""
            if udate > max_date:
                max_date = udate
            fwci_val = rec.get("fwci")
            fwci_str = f"{float(fwci_val):.3f}" if fwci_val is not None else ""
            pct_val = rec.get("cited_by_percentile")
            pct_str = str(max(0, min(100, int(pct_val)))) if pct_val is not None else ""
            writer.writerow([oid, max(0, int(rec.get("cited_by_count") or 0)), fwci_str, pct_str, udate])
            rows += 1
    return {"mode": "metrics-only", "metrics_rows": rows, "max_updated_date": max_date}


def write_full_outputs(
    raw_jsonl: Path,
    out_dir: Path,
    allowed_domains: set[str],
    target_papers: int,
    redirects: dict[str, tuple[str, str]],
    deleted: dict[str, str],
    peer_reviewed_only: bool = False,
    max_refs: int = MAX_REFS_PER_PAPER,
) -> dict[str, Any]:
    papers_f = (out_dir / "papers.csv").open("wt", encoding="utf-8", newline="")
    ext_f = (out_dir / "paper_external_ids.csv").open("wt", encoding="utf-8", newline="")
    authors_f = (out_dir / "authors.csv").open("wt", encoding="utf-8", newline="")
    pa_f = (out_dir / "paper_authors.csv").open("wt", encoding="utf-8", newline="")
    raw_edges_path = out_dir / ".candidate_edges.tmp"
    raw_edges_f = raw_edges_path.open("wt", encoding="utf-8", newline="")

    p_w = csv.writer(papers_f)
    e_w = csv.writer(ext_f)
    a_w = csv.writer(authors_f)
    pa_w = csv.writer(pa_f)
    raw_ed_w = csv.writer(raw_edges_f)

    p_w.writerow([
        "openalex_id", "title", "abstract_text", "published_date", "published_year", "arxiv_version",
        "venue_raw", "venue_tier", "categories", "has_code", "primary_repo_url", "is_open_access",
        "oa_pdf_url", "oa_license", "citation_count", "influential_citation_count", "citation_acceleration",
        "domain_profile", "primary_field", "primary_subfield", "topics", "document_type", "review_status",
        "fwci", "cited_by_percentile", "trust_signals", "openalex_updated_date",
    ])
    e_w.writerow(["openalex_id", "id_type", "external_id"])
    a_w.writerow(["openalex_author_id", "display_name", "orcid"])
    pa_w.writerow(["openalex_id", "openalex_author_id", "author_position", "is_corresponding"])

    seen_papers: set[str] = set()
    seen_authors: set[str] = set()
    review_counts: dict[str, int] = {}
    domain_counts: dict[str, int] = {}
    candidate_edge_count = 0
    internal_edge_count = 0
    pa_count = 0
    skipped_noise = 0
    skipped_deleted = 0
    max_date = ""

    try:
        with raw_jsonl.open("rt", encoding="utf-8") as src:
            for line in src:
                if len(seen_papers) >= target_papers:
                    break
                if not line.strip():
                    continue
                row = json.loads(line)
                oid = short_openalex_id(row.get("id"))
                if not oid:
                    continue
                if oid in redirects:
                    oid = redirects[oid][0]
                if oid in deleted:
                    skipped_deleted += 1
                    continue
                if oid in seen_papers:
                    continue

                pt = row.get("primary_topic") if isinstance(row.get("primary_topic"), dict) else {}
                p_field = (pt.get("field") or {}).get("display_name") if isinstance(pt.get("field"), dict) else None
                p_sub = (pt.get("subfield") or {}).get("display_name") if isinstance(pt.get("subfield"), dict) else None
                domain_profile = classify_domain_profile(p_field, p_sub, pt.get("display_name"))
                if allowed_domains and domain_profile not in allowed_domains:
                    continue

                status, doc_type, venue_raw, source_type, is_core, is_doaj, oa_pdf, oa_lic, extra = evaluate_trust_and_location(row)
                if status == "EXCLUDED_NOISE":
                    skipped_noise += 1
                    continue
                if peer_reviewed_only and status not in ("VERIFIED_HIGH", "PEER_REVIEWED"):
                    continue

                title = str(row.get("title") or "").replace("\x00", "").strip()[:2000]
                if len(title) < 3:
                    continue
                abstract_text = reconstruct_abstract(row.get("abstract_inverted_index"))
                repo_match = REPO_URL_RE.search(abstract_text or "")
                has_code = repo_match is not None
                primary_repo = repo_match.group(0)[:500] if repo_match else ""
                pub_year_raw = row.get("publication_year")
                pub_year = int(pub_year_raw) if isinstance(pub_year_raw, int) and 1900 <= pub_year_raw <= 2100 else None
                pub_date = str(row.get("publication_date") or "")[:10] if pub_year else ""
                doi_norm, arxiv_id, arxiv_ver = normalize_doi_and_arxiv(row.get("doi"))
                venue_tier = classify_venue_tier(venue_raw, source_type, is_core, is_doaj)
                cit_count = max(0, int(row.get("cited_by_count") or 0))
                accel = compute_acceleration(row.get("counts_by_year"), pub_year)
                topics_raw = row.get("topics") or []
                topics = [str(t["display_name"])[:120] for t in topics_raw if isinstance(t, dict) and t.get("display_name")][:8]
                fwci_val = row.get("fwci")
                fwci_str = f"{max(-9999.0, min(9999.0, float(fwci_val))):.3f}" if fwci_val is not None else ""
                pct_val = row.get("cited_by_percentile")
                pct_str = str(max(0, min(100, int(pct_val)))) if pct_val is not None else ""
                udate = str(row.get("updated_date") or "")[:10]
                if udate > max_date:
                    max_date = udate

                seen_papers.add(oid)
                review_counts[status] = review_counts.get(status, 0) + 1
                domain_counts[domain_profile] = domain_counts.get(domain_profile, 0) + 1

                p_w.writerow([
                    oid, title, abstract_text or "", pub_date, pub_year if pub_year is not None else "",
                    arxiv_ver if arxiv_ver is not None else "", venue_raw or "", venue_tier,
                    "{}", "true" if has_code else "false", primary_repo,
                    "true" if extra["is_oa"] else "false", oa_pdf or "", oa_lic or "",
                    cit_count, 0, accel, domain_profile, (p_field or "")[:120], (p_sub or "")[:120],
                    pg_array_literal(topics), doc_type, status, fwci_str, pct_str,
                    json.dumps(extra["trust_signals"], separators=(",", ":")), udate,
                ])
                e_w.writerow([oid, "OPENALEX", oid])
                if doi_norm:
                    e_w.writerow([oid, "DOI", doi_norm])
                if arxiv_id:
                    e_w.writerow([oid, "ARXIV", arxiv_id])

                for pos, auth in enumerate((row.get("authorships") or [])[:MAX_AUTHORS_PER_PAPER], start=1):
                    if not isinstance(auth, dict):
                        continue
                    aobj = auth.get("author") if isinstance(auth.get("author"), dict) else {}
                    aid = short_openalex_id(aobj.get("id"))
                    aname = str(aobj.get("display_name") or "").replace("\x00", "").strip()[:300]
                    if not aid or not aname:
                        continue
                    if aid not in seen_authors:
                        seen_authors.add(aid)
                        orcid = str(aobj.get("orcid") or "")[:64]
                        a_w.writerow([aid, aname, orcid])
                    pa_w.writerow([oid, aid, pos, "true" if auth.get("is_corresponding") else "false"])
                    pa_count += 1

                edge_score = compute_edge_score(cit_count)
                seen_refs: set[str] = set()
                raw_refs = row.get("referenced_works") or []
                if max_refs > 0:
                    raw_refs = raw_refs[:max_refs]
                for ref in raw_refs:
                    rid = short_openalex_id(ref)
                    if not rid:
                        continue
                    if rid in redirects:
                        rid = redirects[rid][0]
                    if rid in deleted or rid == oid or rid in seen_refs:
                        continue
                    seen_refs.add(rid)
                    raw_ed_w.writerow([oid, rid, edge_score])
                    candidate_edge_count += 1
    finally:
        for fh in (papers_f, ext_f, authors_f, pa_f, raw_edges_f):
            fh.close()

    # Pass 2: retain only internal edges whose target exists in seen_papers (10x faster PG COPY)
    with raw_edges_path.open("rt", encoding="utf-8") as src_ed, (out_dir / "citation_edges.csv").open("wt", encoding="utf-8", newline="") as dst_ed:
        ed_w = csv.writer(dst_ed)
        ed_w.writerow(["citing_openalex_id", "cited_openalex_id", "base_edge_score"])
        for row_ed in csv.reader(src_ed):
            if len(row_ed) == 3 and row_ed[1] in seen_papers:
                ed_w.writerow(row_ed)
                internal_edge_count += 1
    raw_edges_path.unlink(missing_ok=True)

    return {
        "mode": "full",
        "papers": len(seen_papers),
        "authors": len(seen_authors),
        "paper_authors": pa_count,
        "candidate_edges": candidate_edge_count,
        "internal_edges": internal_edge_count,
        "skipped_noise": skipped_noise,
        "skipped_deleted": skipped_deleted,
        "max_updated_date": max_date,
        "review_status": review_counts,
        "domain_profile": domain_counts,
    }


def write_reconciliation_csvs(out_dir: Path, redirects: dict[str, tuple[str, str]], deleted: dict[str, str]) -> None:
    with (out_dir / "redirects.csv").open("wt", encoding="utf-8", newline="") as fh:
        w = csv.writer(fh)
        w.writerow(["old_openalex_id", "canonical_openalex_id", "merged_date"])
        for old_id, (canon_id, mdate) in redirects.items():
            w.writerow([old_id, canon_id, mdate])
    with (out_dir / "deleted_ids.csv").open("wt", encoding="utf-8", newline="") as fh:
        w = csv.writer(fh)
        w.writerow(["openalex_id", "deleted_date"])
        for oid, ddate in deleted.items():
            w.writerow([oid, ddate])


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Extract OpenAlex S3 Parquet into PG COPY CSVs.")
    parser.add_argument("--target-papers", type=int, default=10000)
    parser.add_argument("--output-dir", default="data/openalex-etl")
    parser.add_argument("--mode", choices=["full", "metrics-only"], default="full")
    parser.add_argument("--domains", default="CS_AI,BIOMED_HEALTH,GENERAL")
    parser.add_argument("--partition-date", default=None)
    parser.add_argument("--max-shards", type=int, default=25)
    parser.add_argument("--shard-order", choices=["head", "tail"], default="head")
    parser.add_argument("--min-citations", type=int, default=0)
    parser.add_argument("--skip-abstract", action="store_true")
    parser.add_argument("--peer-reviewed-only", action="store_true")
    parser.add_argument("--order-by-citations", action="store_true")
    parser.add_argument("--max-refs", type=int, default=MAX_REFS_PER_PAPER, help="0 for unlimited references")
    parser.add_argument("--duckdb-domain-filter", default=None)
    parser.add_argument("--input-parquet", action="append", default=None)
    parser.add_argument("--merged-ids-csv", default=None)
    parser.add_argument("--deleted-ids-csv", default=None)
    parser.add_argument("--duckdb-bin", default=None)
    return parser.parse_args()


def main() -> int:
    started = time.monotonic()
    args = parse_args()
    out_dir = Path(args.output_dir)
    out_dir.mkdir(parents=True, exist_ok=True)

    duckdb_bin = find_duckdb_bin(args.duckdb_bin)
    sources, snapshot_date = resolve_shard_urls(args)
    redirects = load_redirects(Path(args.merged_ids_csv)) if args.merged_ids_csv else {}
    deleted = load_deleted_ids(Path(args.deleted_ids_csv)) if args.deleted_ids_csv else {}
    allowed_domains = {d.strip() for d in args.domains.split(",") if d.strip()}
    raw_limit = int(args.target_papers * 1.12) + 2000 if args.mode == "full" else args.target_papers

    print(f"[ETL] Extracting from {len(sources)} shards (snapshot={snapshot_date}, order={args.shard_order}, min_citations={args.min_citations}, max_refs={args.max_refs}, order_by_citations={args.order_by_citations})...", file=sys.stderr, flush=True)
    with tempfile.TemporaryDirectory(prefix="citelens_etl_") as tmp:
        raw_jsonl = Path(tmp) / "raw_works.jsonl"
        run_duckdb_export(
            duckdb_bin, sources, raw_jsonl, raw_limit, args.mode,
            bool(args.input_parquet), args.min_citations, args.skip_abstract,
            max_refs=args.max_refs, order_by_citations=args.order_by_citations,
            duckdb_domain_filter=args.duckdb_domain_filter,
        )
        print("[ETL] DuckDB export complete; transforming CSVs...", file=sys.stderr, flush=True)
        write_reconciliation_csvs(out_dir, redirects, deleted)
        if args.mode == "metrics-only":
            summary = write_metrics_outputs(raw_jsonl, out_dir, redirects, deleted)
        else:
            summary = write_full_outputs(
                raw_jsonl, out_dir, allowed_domains, args.target_papers,
                redirects, deleted, peer_reviewed_only=args.peer_reviewed_only,
                max_refs=args.max_refs,
            )

    elapsed = round(time.monotonic() - started, 3)
    summary.update({
        "snapshot_date": snapshot_date,
        "source_count": len(sources),
        "redirects_loaded": len(redirects),
        "deleted_loaded": len(deleted),
        "elapsed_seconds": elapsed,
    })
    (out_dir / "extract_summary.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")
    print(json.dumps(summary, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    sys.exit(main())
