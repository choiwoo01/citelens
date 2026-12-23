-- Reproducible benchmark seed for EXP-01, EXP-01B, EXP-02, EXP-03, EXP-04, EXP-07
-- Loads 10,000 papers (peer-reviewed / preprint / retracted mix), 1->2-hop citation graph rooted at id=1,
-- and 768-dim pgvector embeddings on the first 1,000 peer-reviewed papers.
-- Run: docker exec -i citelens-postgres psql -U citelens -d citelens < benchmarks/seed/load_benchmark_seed.sql

TRUNCATE TABLE outbox_events, analysis_jobs, paper_lenses, citation_edges, paper_external_ids, papers RESTART IDENTITY CASCADE;

INSERT INTO papers (
    title, abstract_text, published_date, published_year, venue_raw, venue_tier,
    categories, has_code, is_open_access, citation_count, influential_citation_count,
    citation_acceleration, domain_profile, document_type, review_status, fwci,
    cited_by_percentile, topics
)
SELECT
    CASE WHEN g % 10 = 0 THEN 'Retrieval Augmented Reasoning Study ' || g
         ELSE 'General Neural Architecture Study ' || g END,
    CASE WHEN g % 10 = 0 THEN 'Efficient retrieval graph indexing benchmark with low memory overhead.'
         ELSE 'Empirical evaluation of deep representation learning models.' END,
    make_date(2018 + (g % 8), 6, 1),
    (2018 + (g % 8))::smallint,
    CASE WHEN (g % 100) < 50 THEN 'arXiv'
         WHEN (g % 100) < 75 THEN 'NeurIPS'
         ELSE 'ICML' END,
    CASE WHEN (g % 100) < 50 THEN 'PREPRINT_ONLY'
         WHEN (g % 100) < 75 THEN 'TOP_CONF'
         ELSE 'OTHER_VENUE' END,
    CASE WHEN g % 2 = 0 THEN ARRAY['cs.CL','cs.IR'] ELSE ARRAY['cs.CV'] END,
    (g % 3 = 0),
    TRUE,
    g,
    g / 4,
    (g / 10.0)::numeric(10,3),
    CASE WHEN g % 7 = 0 THEN 'BIOMED_HEALTH' ELSE 'CS_AI' END,
    CASE WHEN (g % 100) < 50 THEN 'PREPRINT'
         WHEN (g % 100) < 75 THEN 'CONFERENCE_MAIN'
         ELSE 'RESEARCH_ARTICLE' END,
    CASE WHEN (g % 100) < 50 THEN 'PREPRINT'
         WHEN (g % 100) < 75 THEN 'VERIFIED_HIGH'
         WHEN (g % 100) < 95 THEN 'PEER_REVIEWED'
         WHEN (g % 100) < 98 THEN 'CONCERN_FLAGGED'
         ELSE 'RETRACTED' END,
    ((g % 200) / 10.0)::numeric(8,3),
    (g % 100)::smallint,
    CASE WHEN g % 10 = 0 THEN ARRAY['Retrieval Augmented Generation','Information Retrieval']
         ELSE ARRAY['Deep Learning'] END
FROM generate_series(1, 10000) AS g;

-- Ensure seed root id=1 is a VERIFIED_HIGH CS_AI hub paper
UPDATE papers
SET review_status = 'VERIFIED_HIGH',
    domain_profile = 'CS_AI',
    venue_tier = 'TOP_CONF',
    document_type = 'CONFERENCE_MAIN',
    title = 'CiteLens Hub Benchmark Paper'
WHERE id = 1;

-- Hub paper 1 -> 120 outgoing edges (simulates hub explosion for EXP-03 / EXP-04)
INSERT INTO citation_edges (citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score)
SELECT 1, g, (g % 4 = 0), CASE WHEN g % 3 = 0 THEN 'METHODOLOGY' ELSE 'BACKGROUND' END,
       (1.0 - (g - 2) * 0.005)::numeric(6,4)
FROM generate_series(2, 121) AS g
ON CONFLICT DO NOTHING;

-- 2nd hop references for top 20 cited nodes (includes retracted/concern markers in graph)
INSERT INTO citation_edges (citing_paper_id, cited_paper_id, is_influential, intent_type, base_edge_score)
SELECT p.src, p.src + 100 + k, (k = 1), 'BACKGROUND', (0.85 - k * 0.05)::numeric(6,4)
FROM generate_series(2, 21) AS p(src)
CROSS JOIN generate_series(1, 5) AS k
ON CONFLICT DO NOTHING;

-- Populate 768-dim L2-normalized vectors on 1,500 peer-reviewed papers for EXP-07 SQL replay
UPDATE papers p
SET embedding = (
        SELECT array_agg(
            CASE WHEN d = ((p.id % 64) + 1) THEN 0.99::real
                 WHEN d = (((p.id * 7) % 700) + 65) THEN 0.14::real
                 ELSE 0.0::real END
        )::vector(768)
        FROM generate_series(1, 768) AS d
    ),
    embedding_model = 'gemini-embedding-2'
WHERE p.id <= 3000
  AND p.review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED');

ANALYZE papers;
ANALYZE citation_edges;
