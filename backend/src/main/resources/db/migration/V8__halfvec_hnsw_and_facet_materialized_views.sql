-- @citelens-id: CL-PPR-SQL-005
-- @citelens-feature: paper
-- @citelens-layer: migration
-- @citelens-role: 비-트랜잭션 halfvec(768) HNSW 컷오버, FORWARD 역방향 Top-M 인덱스, 패싯·허브 Materialized View 생성
-- @citelens-reqs: FR-101, FR-301, NFR-01, NFR-02, NFR-08
-- @citelens-doc: docs/code-map/modules/paper/CL-PPR-SQL-005.md
-- @citelens-depends-on: CL-PPR-SQL-004, CL-TRE-SQL-001
-- @citelens-db-tables: papers, citation_edges, mv_paper_facet_stats, mv_citation_hub_stats

-- Non-transactional migration (paired with V8__...sql.conf: executeInTransaction=false).
-- Do NOT wrap in BEGIN...COMMIT so CONCURRENTLY executes safely under Flyway 10 and psql autocommit.

-- 1. Build halfvec(768) Partial HNSW expression index concurrently (~50% smaller than vector(768) HNSW)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_papers_peer_reviewed_halfvec_hnsw
    ON papers USING hnsw ((embedding::halfvec(768)) halfvec_cosine_ops)
    WITH (m = 16, ef_construction = 64)
    WHERE merged_into_id IS NULL
      AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
      AND embedding IS NOT NULL;

-- 2. Drop legacy float32 HNSW index concurrently after cutover to avoid double RAM usage
DROP INDEX CONCURRENTLY IF EXISTS idx_papers_peer_reviewed_embedding_hnsw;

-- 3. Add reverse Top-M index for FORWARD recursive dependency trees (eliminates hub Sort, M-02)
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_citation_edges_reverse_top_m
    ON citation_edges (cited_paper_id, base_edge_score DESC, citing_paper_id);

-- 4. Facet stats Materialized View (non-partial pure-column UNIQUE INDEX required for CONCURRENTLY refresh)
CREATE MATERIALIZED VIEW IF NOT EXISTS mv_paper_facet_stats AS
SELECT
    domain_profile,
    review_status,
    venue_tier,
    COALESCE(published_year, 0)::SMALLINT AS published_year,
    COUNT(*)::BIGINT                      AS paper_count,
    COALESCE(SUM(citation_count), 0)::BIGINT AS total_citations
FROM papers
WHERE merged_into_id IS NULL
GROUP BY domain_profile, review_status, venue_tier, COALESCE(published_year, 0);

CREATE UNIQUE INDEX CONCURRENTLY IF NOT EXISTS uq_mv_paper_facet_stats
    ON mv_paper_facet_stats (domain_profile, review_status, venue_tier, published_year);

-- 5. Citation hub stats Materialized View for fast hub diagnostics and analytics
CREATE MATERIALIZED VIEW IF NOT EXISTS mv_citation_hub_stats AS
SELECT
    e.cited_paper_id                                    AS paper_id,
    COUNT(*)::BIGINT                                    AS incoming_edge_count,
    COUNT(*) FILTER (WHERE e.is_influential)::BIGINT    AS influential_incoming_count,
    COALESCE(AVG(e.base_edge_score), 0.0)::REAL         AS avg_edge_score
FROM citation_edges e
GROUP BY e.cited_paper_id;

CREATE UNIQUE INDEX CONCURRENTLY IF NOT EXISTS uq_mv_citation_hub_stats
    ON mv_citation_hub_stats (paper_id);
