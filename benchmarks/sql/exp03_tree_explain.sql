-- EXP-03: 3-hop backward reference traversal with CYCLE + CROSS JOIN LATERAL Top-M pruning
-- Replace :seed_id with an actual hub paper ID after v1.0 Snowball ingestion.

EXPLAIN (ANALYZE, BUFFERS)
WITH RECURSIVE tree(citing_paper_id, cited_paper_id, depth, base_edge_score) AS (
    SELECT e.citing_paper_id, e.cited_paper_id, 1 AS depth, e.base_edge_score
    FROM LATERAL (
        SELECT citing_paper_id, cited_paper_id, base_edge_score
        FROM citation_edges
        WHERE citing_paper_id = 1
        ORDER BY base_edge_score DESC, cited_paper_id ASC
        LIMIT 25
    ) e
    UNION ALL
    SELECT next_e.citing_paper_id, next_e.cited_paper_id, t.depth + 1, next_e.base_edge_score
    FROM tree t
    CROSS JOIN LATERAL (
        SELECT citing_paper_id, cited_paper_id, base_edge_score
        FROM citation_edges
        WHERE citing_paper_id = t.cited_paper_id
        ORDER BY base_edge_score DESC, cited_paper_id ASC
        LIMIT CASE WHEN t.depth = 1 THEN 6 ELSE 3 END
    ) next_e
    WHERE t.depth < 3
) CYCLE cited_paper_id SET is_cycle USING path
SELECT citing_paper_id, cited_paper_id, depth, base_edge_score
FROM tree
WHERE NOT is_cycle;
