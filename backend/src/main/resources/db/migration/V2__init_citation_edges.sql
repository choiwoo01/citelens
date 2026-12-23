-- @citelens-id: CL-TRE-SQL-001
-- @citelens-feature: dependencytree
-- @citelens-layer: migration
-- @citelens-role: citation_edges 테이블 및 양방향 커버링·LATERAL Top-M 인덱스 생성
-- @citelens-reqs: FR-301, FR-302, NFR-02
-- @citelens-doc: docs/code-map/modules/dependencytree/CL-TRE-SQL-001.md
-- @citelens-depends-on: CL-PPR-SQL-001
-- @citelens-db-tables: citation_edges

-- Backward reference edges (citing_paper_id -> cited_paper_id) for 1-3 hop DAG exploration (FR-301, FR-302)
CREATE TABLE citation_edges (
    citing_paper_id     BIGINT      NOT NULL REFERENCES papers(id) ON DELETE CASCADE,
    cited_paper_id      BIGINT      NOT NULL REFERENCES papers(id) ON DELETE CASCADE,
    is_influential      BOOLEAN     NOT NULL DEFAULT FALSE,
    intent_type         VARCHAR(20) NOT NULL DEFAULT 'UNKNOWN'
                                    CHECK (intent_type IN ('METHODOLOGY', 'RESULT', 'BACKGROUND', 'UNKNOWN')),
    base_edge_score     REAL        NOT NULL DEFAULT 0.0
                                    CHECK (base_edge_score >= 0.0 AND base_edge_score <= 1.0),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (citing_paper_id, cited_paper_id),
    CONSTRAINT chk_citation_edges_no_self_loop CHECK (citing_paper_id <> cited_paper_id)
);

-- Forward Top-M covering index for WITH RECURSIVE ... CYCLE + CROSS JOIN LATERAL pruning (EXP-03, NFR-02)
CREATE INDEX idx_citation_edges_forward_top_m
    ON citation_edges (citing_paper_id, base_edge_score DESC, cited_paper_id);

-- Reverse covering index (Index-Only Scan) for Co-citation density calculation (FR-301, EXP-03)
CREATE INDEX idx_citation_edges_reverse_covering
    ON citation_edges (cited_paper_id, citing_paper_id);
