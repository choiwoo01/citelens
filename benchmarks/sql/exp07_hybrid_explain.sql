-- EXP-07: EXPLAIN (ANALYZE, BUFFERS) for Partial HNSW cosine search on pgvector 16
-- Run with: psql "$SPRING_DATASOURCE_URL" -f benchmarks/sql/exp07_hybrid_explain.sql

EXPLAIN (ANALYZE, BUFFERS)
WITH query_vec AS (
    SELECT embedding AS v FROM papers WHERE embedding IS NOT NULL ORDER BY id ASC LIMIT 1
)
SELECT p.id, p.title
FROM papers p, query_vec q
WHERE p.merged_into_id IS NULL
  AND p.review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
  AND p.embedding IS NOT NULL
  AND p.domain_profile = 'CS_AI'
ORDER BY p.embedding <=> q.v ASC
LIMIT 50;
