-- EXP-01: EXPLAIN (ANALYZE, BUFFERS) Before vs After for composite filter search
-- Run with: psql "$SPRING_DATASOURCE_URL" -f benchmarks/sql/exp01_search_explain.sql

-- [Before] Sequential scan anti-pattern (ILIKE + deep OFFSET)
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, title, published_year, citation_acceleration
FROM papers
WHERE title ILIKE '%retrieval%'
  AND merged_into_id IS NULL
ORDER BY citation_acceleration DESC, id DESC
LIMIT 20 OFFSET 400;

-- [After] GIN tsvector + partial composite index + Keyset cursor paging
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, title, published_year, citation_acceleration
FROM papers
WHERE search_vector @@ plainto_tsquery('english', 'retrieval')
  AND venue_tier = 'TOP_CONF'
  AND published_year >= 2020
  AND merged_into_id IS NULL
ORDER BY citation_acceleration DESC, id DESC
LIMIT 20;
