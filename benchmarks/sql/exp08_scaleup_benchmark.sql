-- CiteLens EXP-08 Reproducible Scale-Up SQL Queries (500K OpenAlex real corpus)
-- Run against `citelens_scale` (NEVER mutates `citelens` demo DB).

-- 1. Corpus quality gate (M-02)
SELECT
    COUNT(*) AS papers_total,
    ROUND(100.0 * COUNT(*) FILTER (WHERE review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')) / GREATEST(COUNT(*), 1), 2) AS peer_reviewed_pct,
    (SELECT COUNT(*) FROM citation_edges) AS citation_edges_total,
    (SELECT COUNT(*) FROM authors) AS authors_total,
    (SELECT COUNT(*) FROM paper_authors) AS paper_authors_total,
    (SELECT COALESCE(MAX(cnt), 0) FROM (SELECT COUNT(*) AS cnt FROM citation_edges GROUP BY cited_paper_id) t) AS max_in_degree,
    (SELECT COUNT(*) FROM (SELECT cited_paper_id FROM citation_edges GROUP BY cited_paper_id HAVING COUNT(*) >= 500) h) AS hubs_500plus;

-- 2. Partial FTS search EXPLAIN (ANALYZE, BUFFERS)
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, title, fwci
FROM papers
WHERE merged_into_id IS NULL
  AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
  AND search_vector @@ plainto_tsquery('english', 'neural learning')
ORDER BY citation_acceleration DESC, id DESC
LIMIT 20;

-- 3. Facet aggregation: live GROUP BY vs Materialized View
EXPLAIN (ANALYZE, BUFFERS)
SELECT domain_profile, review_status, venue_tier, published_year, COUNT(*), SUM(citation_count)
FROM papers
WHERE merged_into_id IS NULL
GROUP BY domain_profile, review_status, venue_tier, published_year;

EXPLAIN (ANALYZE, BUFFERS)
SELECT domain_profile, review_status, venue_tier, published_year, paper_count, total_citations
FROM mv_paper_facet_stats;

-- 4. Index validity & bloat hygiene (M-01)
SELECT COUNT(*) AS invalid_index_count FROM pg_index WHERE NOT indisvalid;
SELECT relname, n_live_tup, n_dead_tup, last_autovacuum, last_autoanalyze
FROM pg_stat_user_tables
WHERE schemaname = 'public'
ORDER BY n_live_tup DESC
LIMIT 10;
