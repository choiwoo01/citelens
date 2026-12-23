-- @citelens-id: CL-PPR-SQL-003
-- @citelens-feature: paper
-- @citelens-layer: migration
-- @citelens-role: pgvector 확장, 768차원 임베딩 컬럼 및 동료심사 전용 Partial HNSW 인덱스 추가
-- @citelens-reqs: FR-101, NFR-01
-- @citelens-doc: docs/code-map/modules/paper/CL-PPR-SQL-003.md
-- @citelens-depends-on: CL-PPR-SQL-002
-- @citelens-db-tables: papers

CREATE EXTENSION IF NOT EXISTS vector;

ALTER TABLE papers
    ADD COLUMN embedding       vector(768),
    ADD COLUMN embedding_model VARCHAR(64);

CREATE INDEX idx_papers_peer_reviewed_embedding_hnsw
    ON papers USING hnsw (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 64)
    WHERE merged_into_id IS NULL
      AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED')
      AND embedding IS NOT NULL;
