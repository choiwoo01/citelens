-- @citelens-id: CL-TRE-SQL-002
-- @citelens-feature: dependencytree
-- @citelens-layer: migration
-- @citelens-role: citation_edges 인용 문맥 JSONB(상한 제약)·지지/반박 입장·S2 보강 시각 및 대기 부분 인덱스 추가
-- @citelens-reqs: FR-303, FR-304, NFR-07
-- @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-SQL-002.md
-- @citelens-depends-on: CL-TRE-SQL-001
-- @citelens-db-tables: citation_edges

ALTER TABLE citation_edges
    ADD COLUMN IF NOT EXISTS citation_contexts JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN IF NOT EXISTS citation_stance   VARCHAR(20) NOT NULL DEFAULT 'UNCLASSIFIED',
    ADD COLUMN IF NOT EXISTS s2_enriched_at    TIMESTAMPTZ;

ALTER TABLE citation_edges
    DROP CONSTRAINT IF EXISTS chk_citation_edges_contexts_cap,
    ADD CONSTRAINT chk_citation_edges_contexts_cap
        CHECK (jsonb_typeof(citation_contexts) = 'array'
            AND jsonb_array_length(citation_contexts) <= 2
            AND length(citation_contexts::text) <= 1200);

ALTER TABLE citation_edges
    DROP CONSTRAINT IF EXISTS chk_citation_edges_stance,
    ADD CONSTRAINT chk_citation_edges_stance
        CHECK (citation_stance IN ('SUPPORTING', 'CONTRASTING', 'MENTIONING', 'UNCLASSIFIED'));

CREATE INDEX IF NOT EXISTS idx_citation_edges_s2_pending
    ON citation_edges (citing_paper_id)
    WHERE s2_enriched_at IS NULL;
