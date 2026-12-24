#!/usr/bin/env python3
"""Automated EXP-08 500K Scale-Up & pgvector 1.0 Quantization Benchmark Runner.

Executes directly against `citelens_scale` inside `citelens-postgres` via psql,
keeping container RAM bounded (drops temporary comparison HNSW indexes between runs)
and records JSON + EXPLAIN (ANALYZE, BUFFERS) excerpts.

Note: Paper metadata, authors, citations, and review_status are 100% REAL OpenAlex S3
data; 768d embeddings are deterministic, unique topic-clustered unit vectors computed
inside PostgreSQL (32 centroids x 64^3 perturbations = 8.4M distinct vectors) for
reproducible vector-index memory, build-time, over-filtering, and exact Recall@10
benchmarking without incurring external Gemini embedding API cost on 500K rows.
"""

from __future__ import annotations

import argparse
import json
import math
from pathlib import Path
import random
import re
import statistics
import subprocess
import sys
import time
from typing import Any

EXEC_TIME_RE = re.compile(r"Execution Time:\s+([0-9.]+)\s+ms")
HIT_RE = re.compile(r"shared hit=(\d+)")
READ_RE = re.compile(r"shared read=(\d+)")


def psql_raw(db: str, sql: str, user: str = "citelens", tuples_only: bool = False) -> tuple[str, str, float]:
    cmd = ["docker", "compose", "exec", "-T", "postgres", "psql", "-v", "ON_ERROR_STOP=1", "-U", user, "-d", db]
    if tuples_only:
        cmd += ["-t", "-A", "-F", "|"]
    t0 = time.monotonic()
    proc = subprocess.run(cmd, input=sql, text=True, capture_output=True)
    elapsed_ms = (time.monotonic() - t0) * 1000.0
    if proc.returncode != 0:
        raise RuntimeError(f"psql failed (rc={proc.returncode}): {proc.stderr[-2000:]}")
    return proc.stdout.strip(), proc.stderr.strip(), elapsed_ms


def psql(db: str, sql: str, user: str = "citelens", tuples_only: bool = False) -> tuple[str, float]:
    stdout, _, elapsed_ms = psql_raw(db, sql, user=user, tuples_only=tuples_only)
    return stdout, elapsed_ms


def read_vmstat_swap() -> dict[str, int]:
    vals: dict[str, int] = {"pswpin": 0, "pswpout": 0}
    try:
        for line in Path("/proc/vmstat").read_text(encoding="utf-8").splitlines():
            parts = line.split()
            if len(parts) == 2 and parts[0] in vals:
                vals[parts[0]] = int(parts[1])
    except OSError:
        pass
    return vals


def parse_explain(out: str) -> dict[str, Any]:
    exec_m = EXEC_TIME_RE.search(out)
    hits = [int(x) for x in HIT_RE.findall(out)]
    reads = [int(x) for x in READ_RE.findall(out)]
    first_scan = next((line.strip() for line in out.splitlines() if "Scan" in line or "Bitmap" in line), "")
    has_sort = any("Sort  (" in line or "->  Sort" in line for line in out.splitlines())
    return {
        "execution_ms": float(exec_m.group(1)) if exec_m else -1.0,
        "shared_hit": hits[0] if hits else 0,
        "shared_read": reads[0] if reads else 0,
        "top_scan": first_scan[:160],
        "has_sort": has_sort,
        "excerpt": "\n".join(out.splitlines()[:18]),
    }


def make_centroid(cluster_id: int, dims: int = 768) -> list[float]:
    rng = random.Random(cluster_id * 100003 + 7)
    vec = [0.0] * dims
    base = (cluster_id * 24) % dims
    for i in range(24):
        vec[(base + i) % dims] = 1.0 + rng.uniform(-0.15, 0.15)
    for _ in range(20):
        vec[rng.randrange(dims)] += rng.uniform(-0.08, 0.08)
    norm = math.sqrt(sum(v * v for v in vec)) or 1.0
    return [v / norm for v in vec]


def make_perturbation(bucket_id: int, seed_offset: int, scale: float, dims: int = 768) -> list[float]:
    rng = random.Random(seed_offset + bucket_id * 7919)
    vec = [rng.gauss(0.0, 1.0) for _ in range(dims)]
    norm = math.sqrt(sum(v * v for v in vec)) or 1.0
    return [(v / norm) * scale for v in vec]


def make_query_vector(cluster_id: int, q_idx: int, dims: int = 768) -> list[float]:
    c = make_centroid(cluster_id, dims)
    p = make_perturbation(q_idx, 99991 + cluster_id * 31, 0.18, dims)
    combined = [a + b for a, b in zip(c, p)]
    norm = math.sqrt(sum(v * v for v in combined)) or 1.0
    return [v / norm for v in combined]


def vec_literal(vec: list[float]) -> str:
    return "[" + ",".join(f"{v:.5f}" for v in vec) + "]"


def bit_literal(vec: list[float]) -> str:
    return "".join("1" if v >= 0.0 else "0" for v in vec)


def recall_at_k(truth: list[int], pred: list[int], k: int = 10) -> float:
    if not truth:
        return 0.0
    t_set = set(truth[:k])
    return len(t_set.intersection(pred[:k])) / float(len(t_set))


def populate_unique_vectors(db: str) -> float:
    t0 = time.monotonic()
    c0_vals = ",".join(f"({i}, '{vec_literal(make_centroid(i))}'::vector(768))" for i in range(32))
    c1_vals = ",".join(f"({i}, '{vec_literal(make_perturbation(i, 1009, 0.22))}'::vector(768))" for i in range(64))
    c2_vals = ",".join(f"({i}, '{vec_literal(make_perturbation(i, 2027, 0.11))}'::vector(768))" for i in range(64))
    c3_vals = ",".join(f"({i}, '{vec_literal(make_perturbation(i, 3041, 0.055))}'::vector(768))" for i in range(64))

    psql(db, f"""
    DROP TABLE IF EXISTS _exp08_c0, _exp08_c1, _exp08_c2, _exp08_c3;
    CREATE UNLOGGED TABLE _exp08_c0 (cid INT PRIMARY KEY, v vector(768));
    CREATE UNLOGGED TABLE _exp08_c1 (cid INT PRIMARY KEY, v vector(768));
    CREATE UNLOGGED TABLE _exp08_c2 (cid INT PRIMARY KEY, v vector(768));
    CREATE UNLOGGED TABLE _exp08_c3 (cid INT PRIMARY KEY, v vector(768));
    INSERT INTO _exp08_c0 VALUES {c0_vals};
    INSERT INTO _exp08_c1 VALUES {c1_vals};
    INSERT INTO _exp08_c2 VALUES {c2_vals};
    INSERT INTO _exp08_c3 VALUES {c3_vals};

    UPDATE papers p
    SET embedding = l2_normalize(c0.v + c1.v + c2.v + c3.v),
        embedding_model = 'exp08-topic-cluster-unique-768d'
    FROM _exp08_c0 c0, _exp08_c1 c1, _exp08_c2 c2, _exp08_c3 c3
    WHERE p.embedding IS NULL
      AND p.merged_into_id IS NULL
      AND p.review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
      AND c0.cid = (abs(hashtext(COALESCE(p.primary_subfield, p.domain_profile))) % 32)
      AND c1.cid = (p.id % 64)
      AND c2.cid = ((p.id / 64) % 64)
      AND c3.cid = ((p.id / 4096) % 64);

    DROP TABLE _exp08_c0, _exp08_c1, _exp08_c2, _exp08_c3;
    VACUUM ANALYZE papers;
    """)
    return round(time.monotonic() - t0, 2)


def measure_corpus(db: str) -> dict[str, Any]:
    out, _ = psql(db, """
        SELECT
            COUNT(*),
            COUNT(*) FILTER (WHERE review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')),
            COUNT(*) FILTER (WHERE embedding IS NOT NULL),
            (SELECT COUNT(*) FROM citation_edges),
            (SELECT COUNT(*) FROM authors),
            (SELECT COUNT(*) FROM paper_authors),
            (SELECT COALESCE(MAX(cnt), 0) FROM (SELECT COUNT(*) AS cnt FROM citation_edges GROUP BY cited_paper_id) t),
            (SELECT COUNT(*) FROM (SELECT cited_paper_id FROM citation_edges GROUP BY cited_paper_id HAVING COUNT(*) >= 500) h),
            (SELECT COUNT(*) FROM citation_edges ce LEFT JOIN papers p1 ON p1.id=ce.citing_paper_id LEFT JOIN papers p2 ON p2.id=ce.cited_paper_id WHERE p1.id IS NULL OR p2.id IS NULL),
            pg_size_pretty(pg_database_size(current_database())),
            pg_size_pretty(pg_relation_size('papers')),
            pg_size_pretty(pg_total_relation_size('citation_edges'))
        FROM papers;
    """, tuples_only=True)
    p = out.split("|")
    total = int(p[0])
    pr = int(p[1])
    return {
        "papers_total": total,
        "peer_reviewed_count": pr,
        "peer_reviewed_pct": round(100.0 * pr / max(total, 1), 2),
        "embedded_count": int(p[2]),
        "citation_edges_total": int(p[3]),
        "authors_total": int(p[4]),
        "paper_authors_total": int(p[5]),
        "max_in_degree": int(p[6]),
        "hubs_500plus": int(p[7]),
        "orphan_edges": int(p[8]),
        "db_size": p[9],
        "papers_heap_size": p[10],
        "citation_edges_total_size": p[11],
    }


def measure_scale_curve(db: str, total_papers: int) -> list[dict[str, Any]]:
    points = [n for n in (10000, 50000, 100000, 250000, 500000) if n <= total_papers]
    if total_papers not in points and total_papers > 0:
        points.append(total_papers)
    results: list[dict[str, Any]] = []
    for n in points:
        if n == total_papers:
            tbl = "papers"
            mv_tbl = "mv_paper_facet_stats"
            is_temp = False
        else:
            tbl = "_exp08_slice"
            mv_tbl = "_exp08_slice_mv"
            is_temp = True
            psql(db, f"""
                DROP TABLE IF EXISTS {mv_tbl}, {tbl};
                CREATE UNLOGGED TABLE {tbl} AS
                SELECT id, title, abstract_text, domain_profile, review_status, venue_tier,
                       published_year, citation_count, citation_acceleration, fwci, merged_into_id, search_vector
                FROM papers ORDER BY id LIMIT {n};
                CREATE INDEX _exp08_sl_fts ON {tbl} USING GIN (search_vector)
                    WHERE merged_into_id IS NULL AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED');
                CREATE INDEX _exp08_sl_bt ON {tbl} (citation_acceleration DESC, id DESC)
                    WHERE merged_into_id IS NULL AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED');
                CREATE UNLOGGED TABLE {mv_tbl} AS
                SELECT domain_profile, review_status, venue_tier,
                       COALESCE(published_year, 0)::SMALLINT AS published_year,
                       COUNT(*)::BIGINT AS paper_count,
                       COALESCE(SUM(citation_count), 0)::BIGINT AS total_citations
                FROM {tbl} WHERE merged_into_id IS NULL
                GROUP BY domain_profile, review_status, venue_tier, COALESCE(published_year, 0);
                ANALYZE {tbl}; ANALYZE {mv_tbl};
            """)
        fts_out, _ = psql(db, f"""
            EXPLAIN (ANALYZE, BUFFERS)
            SELECT id, title, fwci FROM {tbl}
            WHERE merged_into_id IS NULL
              AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
              AND search_vector @@ plainto_tsquery('english', 'neural learning')
            ORDER BY citation_acceleration DESC, id DESC LIMIT 20;
        """)
        bt_out, _ = psql(db, f"""
            EXPLAIN (ANALYZE, BUFFERS)
            SELECT id, title, citation_count FROM {tbl}
            WHERE merged_into_id IS NULL
              AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
              AND domain_profile = 'CS_AI' AND published_year >= 2020
            ORDER BY citation_acceleration DESC, id DESC LIMIT 20;
        """)
        live_out, _ = psql(db, f"""
            EXPLAIN (ANALYZE, BUFFERS)
            SELECT domain_profile, review_status, venue_tier, COALESCE(published_year, 0), COUNT(*), SUM(citation_count)
            FROM {tbl} WHERE merged_into_id IS NULL
            GROUP BY domain_profile, review_status, venue_tier, COALESCE(published_year, 0);
        """)
        mv_out, _ = psql(db, f"""
            EXPLAIN (ANALYZE, BUFFERS)
            SELECT domain_profile, review_status, venue_tier, published_year, paper_count, total_citations
            FROM {mv_tbl};
        """)
        size_out, _ = psql(db, f"SELECT pg_relation_size('{tbl}');", tuples_only=True)
        entry = {
            "scale_papers": n,
            "table_mb": round(int(size_out) / 1048576.0, 2),
            "fts": parse_explain(fts_out),
            "btree": parse_explain(bt_out),
            "live_groupby": parse_explain(live_out),
            "mv_select": parse_explain(mv_out),
        }
        results.append(entry)
        print(
            f"[EXP-08] Curve {n:>7d}: fts={entry['fts']['execution_ms']}ms, "
            f"btree={entry['btree']['execution_ms']}ms, live_gb={entry['live_groupby']['execution_ms']}ms, "
            f"mv={entry['mv_select']['execution_ms']}ms",
            flush=True,
        )
        if is_temp:
            psql(db, f"DROP TABLE IF EXISTS {mv_tbl}, {tbl};")
    return results


def measure_facets_and_trees(db: str, mv_facet_ms: float, mv_hub_ms: float) -> dict[str, Any]:
    hub_id_out, _ = psql(db, """
        SELECT cited_paper_id FROM citation_edges GROUP BY cited_paper_id ORDER BY COUNT(*) DESC LIMIT 1;
    """, tuples_only=True)
    hub_id = int(hub_id_out) if hub_id_out else 1
    seed_citing_out, _ = psql(db, """
        SELECT citing_paper_id FROM citation_edges GROUP BY citing_paper_id ORDER BY COUNT(*) DESC LIMIT 1;
    """, tuples_only=True)
    seed_citing = int(seed_citing_out) if seed_citing_out else 1

    fwd_sql = f"""
        EXPLAIN (ANALYZE, BUFFERS)
        WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, base_edge_score) AS (
            SELECT e.citing_paper_id, e.cited_paper_id, 1, e.base_edge_score
            FROM LATERAL (
                SELECT citing_paper_id, cited_paper_id, base_edge_score
                FROM citation_edges WHERE cited_paper_id = {hub_id}
                ORDER BY base_edge_score DESC, citing_paper_id ASC LIMIT 25
            ) e
            UNION ALL
            SELECT n.citing_paper_id, n.cited_paper_id, t.depth + 1, n.base_edge_score
            FROM tree t CROSS JOIN LATERAL (
                SELECT citing_paper_id, cited_paper_id, base_edge_score
                FROM citation_edges WHERE cited_paper_id = t.citing_paper_id
                ORDER BY base_edge_score DESC, citing_paper_id ASC LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
            ) n WHERE t.depth < 3
        ) CYCLE citing_paper_id SET is_cycle USING path
        SELECT * FROM tree WHERE NOT is_cycle;
    """
    fwd_after_out, _ = psql(db, fwd_sql)
    psql(db, "DROP INDEX CONCURRENTLY IF EXISTS idx_citation_edges_reverse_top_m;")
    fwd_before_out, _ = psql(db, fwd_sql)
    _, rebuild_ms = psql(db, "SET maintenance_work_mem = '512MB'; CREATE INDEX CONCURRENTLY idx_citation_edges_reverse_top_m ON citation_edges (cited_paper_id, base_edge_score DESC, citing_paper_id);")

    bwd_out, _ = psql(db, f"""
        EXPLAIN (ANALYZE, BUFFERS)
        WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, base_edge_score) AS (
            SELECT e.citing_paper_id, e.cited_paper_id, 1, e.base_edge_score
            FROM LATERAL (
                SELECT citing_paper_id, cited_paper_id, base_edge_score
                FROM citation_edges WHERE citing_paper_id = {seed_citing}
                ORDER BY base_edge_score DESC, cited_paper_id ASC LIMIT 25
            ) e
            UNION ALL
            SELECT n.citing_paper_id, n.cited_paper_id, t.depth + 1, n.base_edge_score
            FROM tree t CROSS JOIN LATERAL (
                SELECT citing_paper_id, cited_paper_id, base_edge_score
                FROM citation_edges WHERE citing_paper_id = t.cited_paper_id
                ORDER BY base_edge_score DESC, cited_paper_id ASC LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
            ) n WHERE t.depth < 3
        ) CYCLE cited_paper_id SET is_cycle USING path
        SELECT * FROM tree WHERE NOT is_cycle;
    """)

    return {
        "hub_paper_id": hub_id,
        "seed_citing_id": seed_citing,
        "mv_facet_refresh_ms": round(mv_facet_ms, 1),
        "mv_hub_refresh_ms": round(mv_hub_ms, 1),
        "forward_tree_before_no_topm_idx": parse_explain(fwd_before_out),
        "forward_tree_after_topm_idx": parse_explain(fwd_after_out),
        "reverse_topm_index_build_ms": round(rebuild_ms, 1),
        "backward_tree_3hop": parse_explain(bwd_out),
    }


def _run_10q_recall_and_latency(
    db: str,
    table: str,
    where_base: str,
    queries: list[tuple[list[float], str, str]],
    truths: list[list[int]],
    mode: str,
) -> dict[str, Any]:
    recalls: list[float] = []
    exec_times: list[float] = []
    sample_explain: dict[str, Any] = {}

    for idx, ((_, q_lit, q_bit), truth) in enumerate(zip(queries, truths)):
        if mode == "vector_f32":
            ids_sql = f"SELECT id FROM {table} WHERE {where_base} ORDER BY embedding <=> '{q_lit}'::vector(768) ASC LIMIT 10;"
            exp_sql = f"EXPLAIN (ANALYZE, BUFFERS) {ids_sql}"
        elif mode == "halfvec_f16":
            ids_sql = f"""
                BEGIN;
                SET LOCAL hnsw.iterative_scan = relaxed_order;
                SET LOCAL hnsw.max_scan_tuples = 20000;
                SELECT id FROM {table} WHERE {where_base} ORDER BY (embedding::halfvec(768)) <=> '{q_lit}'::halfvec(768) ASC LIMIT 10;
                COMMIT;
            """
            exp_sql = f"""
                BEGIN;
                SET LOCAL hnsw.iterative_scan = relaxed_order;
                SET LOCAL hnsw.max_scan_tuples = 20000;
                EXPLAIN (ANALYZE, BUFFERS) SELECT id FROM {table} WHERE {where_base} ORDER BY (embedding::halfvec(768)) <=> '{q_lit}'::halfvec(768) ASC LIMIT 10;
                COMMIT;
            """
        else:
            ids_sql = f"""
                SELECT id FROM (
                    SELECT id, embedding FROM {table} WHERE {where_base}
                    ORDER BY binary_quantize(embedding)::bit(768) <~> '{q_bit}'::bit(768) ASC LIMIT 300
                ) cand
                ORDER BY (cand.embedding::halfvec(768)) <=> '{q_lit}'::halfvec(768) ASC LIMIT 10;
            """
            exp_sql = f"EXPLAIN (ANALYZE, BUFFERS) {ids_sql}"
        ids_out, _ = psql(db, ids_sql, tuples_only=True)
        pred = [int(ln) for ln in ids_out.splitlines() if ln.strip().isdigit()]
        recalls.append(recall_at_k(truth, pred, 10))
        exp_out, _ = psql(db, exp_sql)
        parsed = parse_explain(exp_out)
        if parsed["execution_ms"] >= 0:
            exec_times.append(parsed["execution_ms"])
        if idx == 0:
            sample_explain = parsed

    exec_sorted = sorted(exec_times)
    p95 = exec_sorted[min(len(exec_sorted) - 1, int(math.ceil(0.95 * len(exec_sorted))) - 1)] if exec_sorted else -1.0
    return {
        "recall_at_10_avg": round(statistics.mean(recalls), 4) if recalls else 0.0,
        "recall_at_10_min": round(min(recalls), 4) if recalls else 0.0,
        "exec_ms_avg": round(statistics.mean(exec_times), 3) if exec_times else -1.0,
        "exec_ms_p95": round(p95, 3),
        "sample_explain": sample_explain,
    }


def benchmark_vector_table(
    db: str,
    label: str,
    table: str,
    where_base: str,
    queries: list[tuple[list[float], str, str]],
    run_overfilter: bool,
) -> dict[str, Any]:
    print(f"[EXP-08] Vector suite [{label}] on {table}: computing exact 10-query ground truth...", flush=True)
    truths: list[list[int]] = []
    exact_times: list[float] = []
    for idx, (_, q_lit, _) in enumerate(queries):
        out, elapsed = psql(db, f"""
            BEGIN;
            SET LOCAL enable_indexscan = off;
            SET LOCAL enable_bitmapscan = off;
            SELECT id FROM {table} WHERE {where_base} ORDER BY embedding <=> '{q_lit}'::vector(768) ASC LIMIT 10;
            COMMIT;
        """, tuples_only=True)
        truths.append([int(ln) for ln in out.splitlines() if ln.strip().isdigit()])
        if idx < 3:
            exact_times.append(elapsed)

    if table == "papers":
        psql(db, "DROP INDEX CONCURRENTLY IF EXISTS idx_papers_peer_reviewed_halfvec_hnsw;")
        psql(db, "DROP INDEX CONCURRENTLY IF EXISTS idx_papers_peer_reviewed_embedding_hnsw;")

    hv_idx = "idx_papers_peer_reviewed_halfvec_hnsw" if table == "papers" else f"idx_exp08_{label}_hv"
    f32_idx = f"idx_exp08_{label}_f32"
    bit_idx = f"idx_exp08_{label}_bit"

    # 1. halfvec(768)
    print(f"[EXP-08] [{label}] Building halfvec(768) HNSW...", flush=True)
    _, hv_stderr, hv_build_ms = psql_raw(db, f"""
        SET maintenance_work_mem = '1GB';
        CREATE INDEX CONCURRENTLY {hv_idx} ON {table} USING hnsw ((embedding::halfvec(768)) halfvec_cosine_ops)
        WITH (m = 16, ef_construction = 64) WHERE {where_base};
    """)
    hv_notices = [ln for ln in hv_stderr.splitlines() if ln.strip()]
    hv_size, _ = psql(db, f"SELECT pg_relation_size('{hv_idx}');", tuples_only=True)
    hv_metrics = _run_10q_recall_and_latency(db, table, where_base, queries, truths, "halfvec_f16")

    overfilter: dict[str, Any] = {}
    rare_filter: dict[str, Any] = {}
    if run_overfilter:
        # Use an unindexed low-selectivity predicate (fwci or has_code) so planner scans halfvec HNSW, not B-Tree.
        chosen_pred = "has_code = true"
        chosen_rows = 0
        for thr in (25, 20, 15, 10, 8, 5):
            cnt_out, _ = psql(db, f"SELECT COUNT(*) FROM {table} WHERE {where_base} AND fwci >= {thr};", tuples_only=True)
            cnt = int(cnt_out or "0")
            if 1000 <= cnt <= 15000:
                chosen_pred = f"fwci >= {thr}"
                chosen_rows = cnt
                break
        if chosen_rows == 0:
            cnt_out, _ = psql(db, f"SELECT COUNT(*) FROM {table} WHERE {where_base} AND has_code = true;", tuples_only=True)
            chosen_rows = int(cnt_out or "0")
        rare_filter = {"predicate": chosen_pred, "rows": chosen_rows}
        q0_lit = queries[0][1]
        filt_truth_out, _ = psql(db, f"""
            BEGIN;
            SET LOCAL enable_indexscan = off;
            SET LOCAL enable_bitmapscan = off;
            SELECT id FROM {table}
            WHERE {where_base} AND {chosen_pred}
            ORDER BY (embedding::halfvec(768)) <=> '{q0_lit}'::halfvec(768) ASC LIMIT 10;
            COMMIT;
        """, tuples_only=True)
        filt_truth = [int(ln) for ln in filt_truth_out.splitlines() if ln.strip().isdigit()]
        for mode in ("off", "strict_order", "relaxed_order"):
            max_sql = "SET LOCAL hnsw.max_scan_tuples = 20000;" if mode != "off" else ""
            ids_out, elapsed = psql(db, f"""
                BEGIN;
                SET LOCAL hnsw.iterative_scan = {mode};
                {max_sql}
                SELECT id FROM {table}
                WHERE {where_base} AND {chosen_pred}
                ORDER BY (embedding::halfvec(768)) <=> '{q0_lit}'::halfvec(768) ASC LIMIT 10;
                COMMIT;
            """, tuples_only=True)
            exp_out, _ = psql(db, f"""
                BEGIN;
                SET LOCAL hnsw.iterative_scan = {mode};
                {max_sql}
                EXPLAIN (ANALYZE, BUFFERS)
                SELECT id FROM {table}
                WHERE {where_base} AND {chosen_pred}
                ORDER BY (embedding::halfvec(768)) <=> '{q0_lit}'::halfvec(768) ASC LIMIT 10;
                COMMIT;
            """)
            ret = [int(ln) for ln in ids_out.splitlines() if ln.strip().isdigit()]
            overfilter[mode] = {
                "returned_count": len(ret),
                "recall_at_10": round(recall_at_k(filt_truth, ret, 10), 4),
                "elapsed_ms": round(elapsed, 2),
                "explain": parse_explain(exp_out),
            }

    psql(db, f"DROP INDEX CONCURRENTLY IF EXISTS {hv_idx};")

    # 2. float32 vector(768)
    print(f"[EXP-08] [{label}] Building float32 vector(768) HNSW...", flush=True)
    _, f32_stderr, f32_build_ms = psql_raw(db, f"""
        SET maintenance_work_mem = '1GB';
        CREATE INDEX CONCURRENTLY {f32_idx} ON {table} USING hnsw (embedding vector_cosine_ops)
        WITH (m = 16, ef_construction = 64) WHERE {where_base};
    """)
    f32_notices = [ln for ln in f32_stderr.splitlines() if ln.strip()]
    f32_size, _ = psql(db, f"SELECT pg_relation_size('{f32_idx}');", tuples_only=True)
    f32_metrics = _run_10q_recall_and_latency(db, table, where_base, queries, truths, "vector_f32")
    psql(db, f"DROP INDEX CONCURRENTLY IF EXISTS {f32_idx};")

    # 3. bit(768) binary quantization + rerank 300
    print(f"[EXP-08] [{label}] Building bit(768) BQ HNSW...", flush=True)
    _, bit_stderr, bit_build_ms = psql_raw(db, f"""
        SET maintenance_work_mem = '1GB';
        CREATE INDEX CONCURRENTLY {bit_idx} ON {table} USING hnsw ((binary_quantize(embedding)::bit(768)) bit_hamming_ops)
        WITH (m = 16, ef_construction = 64) WHERE {where_base};
    """)
    bit_notices = [ln for ln in bit_stderr.splitlines() if ln.strip()]
    bit_size, _ = psql(db, f"SELECT pg_relation_size('{bit_idx}');", tuples_only=True)
    bit_metrics = _run_10q_recall_and_latency(db, table, where_base, queries, truths, "bit_bq_rerank300")
    psql(db, f"DROP INDEX CONCURRENTLY IF EXISTS {bit_idx};")

    if table == "papers":
        print("[EXP-08] Restoring production halfvec(768) HNSW index on papers...", flush=True)
        psql_raw(db, f"""
            SET maintenance_work_mem = '1GB';
            CREATE INDEX CONCURRENTLY {hv_idx} ON {table} USING hnsw ((embedding::halfvec(768)) halfvec_cosine_ops)
            WITH (m = 16, ef_construction = 64) WHERE {where_base};
        """)

    return {
        "label": label,
        "exact_seq_ms_sample_avg": round(statistics.mean(exact_times), 1) if exact_times else -1.0,
        "vector_f32": {"build_s": round(f32_build_ms / 1000.0, 2), "size_mb": round(int(f32_size) / 1048576.0, 2), "notices": f32_notices, **f32_metrics},
        "halfvec_f16": {"build_s": round(hv_build_ms / 1000.0, 2), "size_mb": round(int(hv_size) / 1048576.0, 2), "notices": hv_notices, **hv_metrics},
        "bit_bq_rerank300": {"build_s": round(bit_build_ms / 1000.0, 2), "size_mb": round(int(bit_size) / 1048576.0, 2), "notices": bit_notices, **bit_metrics},
        "rare_filter": rare_filter,
        "overfilter_iterative_scan": overfilter,
    }


def measure_hygiene(db: str) -> dict[str, Any]:
    invalid_out, _ = psql(db, "SELECT COUNT(*) FROM pg_index WHERE NOT indisvalid;", tuples_only=True)
    bloat_out, _ = psql(db, """
        SELECT relname, n_live_tup, n_dead_tup, pg_size_pretty(pg_relation_size(relid)), pg_size_pretty(pg_indexes_size(relid))
        FROM pg_stat_user_tables WHERE schemaname = 'public' ORDER BY n_live_tup DESC LIMIT 8;
    """, tuples_only=True)
    mem_out = subprocess.run(["free", "-h"], text=True, capture_output=True).stdout.strip()
    return {
        "invalid_indexes": int(invalid_out),
        "tables": bloat_out.splitlines(),
        "free_h": mem_out,
    }


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--db", default="citelens_scale")
    parser.add_argument("--output", default="data/exp08-results.json")
    parser.add_argument("--skip-vectors", action="store_true")
    parser.add_argument("--skip-100k-vectors", action="store_true")
    args = parser.parse_args()

    mem_before = subprocess.run(["free", "-h"], text=True, capture_output=True).stdout.strip()
    vmstat_before = read_vmstat_swap()
    print(f"[EXP-08] Starting benchmark on '{args.db}'...\n{mem_before}", flush=True)

    vec_pop_s = 0.0
    if not args.skip_vectors:
        print("[EXP-08] Populating unique 768d topic-clustered unit vectors in PostgreSQL...", flush=True)
        vec_pop_s = populate_unique_vectors(args.db)
        print(f"[EXP-08] Unique vectors ready in {vec_pop_s}s", flush=True)

    corpus = measure_corpus(args.db)
    print(f"[EXP-08] Corpus: {json.dumps(corpus)}", flush=True)

    print("[EXP-08] Refreshing materialized views CONCURRENTLY before 500K scale curve...", flush=True)
    _, mv_facet_ms = psql(args.db, "REFRESH MATERIALIZED VIEW CONCURRENTLY mv_paper_facet_stats;")
    _, mv_hub_ms = psql(args.db, "REFRESH MATERIALIZED VIEW CONCURRENTLY mv_citation_hub_stats;")
    psql(args.db, "ANALYZE mv_paper_facet_stats; ANALYZE mv_citation_hub_stats;")

    scale_curve = measure_scale_curve(args.db, corpus["papers_total"])
    facets_trees = measure_facets_and_trees(args.db, mv_facet_ms, mv_hub_ms)
    print(
        f"[EXP-08] Facets/Trees done (facet MV={facets_trees['mv_facet_refresh_ms']}ms, "
        f"hub MV={facets_trees['mv_hub_refresh_ms']}ms, "
        f"fwd before={facets_trees['forward_tree_before_no_topm_idx']['execution_ms']}ms -> "
        f"after={facets_trees['forward_tree_after_topm_idx']['execution_ms']}ms)",
        flush=True,
    )

    queries: list[tuple[list[float], str, str]] = []
    for i in range(10):
        qv = make_query_vector(i % 32, i)
        queries.append((qv, vec_literal(qv), bit_literal(qv)))

    where_pr = "merged_into_id IS NULL AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED') AND embedding IS NOT NULL"
    quant_100k: dict[str, Any] = {}
    if not args.skip_100k_vectors and corpus["embedded_count"] >= 100000:
        psql(args.db, f"""
            DROP TABLE IF EXISTS _exp08_vec100k;
            CREATE UNLOGGED TABLE _exp08_vec100k AS
            SELECT id, domain_profile, published_year, embedding FROM papers
            WHERE {where_pr} ORDER BY id LIMIT 100000;
            ANALYZE _exp08_vec100k;
        """)
        quant_100k = benchmark_vector_table(args.db, "100k", "_exp08_vec100k", "embedding IS NOT NULL", queries, run_overfilter=False)
        psql(args.db, "DROP TABLE IF EXISTS _exp08_vec100k;")

    quant_full = benchmark_vector_table(args.db, "full", "papers", where_pr, queries, run_overfilter=True)
    hygiene = measure_hygiene(args.db)
    vmstat_after = read_vmstat_swap()
    docker_stats = subprocess.run(
        ["docker", "stats", "--no-stream", "--format", "{{.Name}}: {{.MemUsage}} ({{.MemPerc}}) / CPU {{.CPUPerc}}"],
        text=True, capture_output=True,
    ).stdout.strip()

    payload = {
        "db": args.db,
        "free_h_before": mem_before,
        "free_h_after": hygiene["free_h"],
        "vmstat_swap_delta": {
            "pswpin_delta": vmstat_after["pswpin"] - vmstat_before["pswpin"],
            "pswpout_delta": vmstat_after["pswpout"] - vmstat_before["pswpout"],
        },
        "docker_stats_after": docker_stats,
        "vector_populate_seconds": vec_pop_s,
        "corpus": corpus,
        "scale_curve": scale_curve,
        "facets_and_trees": facets_trees,
        "vector_quantization_100k": quant_100k,
        "vector_quantization_full": quant_full,
        "hygiene": hygiene,
    }
    out_path = Path(args.output)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(payload, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"[EXP-08] Saved full results -> {out_path}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
