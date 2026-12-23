-- @citelens-id: CL-LNS-SQL-001
-- @citelens-feature: lens
-- @citelens-layer: migration
-- @citelens-role: paper_lenses 5축 저자 관점 JSONB 및 prompt_version 버전 관리 스키마 생성
-- @citelens-reqs: FR-401, FR-402, NFR-04, NFR-07
-- @citelens-doc: docs/code-map/modules/lens/CL-LNS-SQL-001.md
-- @citelens-depends-on: CL-PPR-SQL-001
-- @citelens-db-tables: paper_lenses

-- Structured 5-axis author perspective storage; PDF raw files are NEVER persisted (NFR-07)
CREATE TABLE paper_lenses (
    id                      BIGSERIAL       PRIMARY KEY,
    paper_id                BIGINT          NOT NULL REFERENCES papers(id) ON DELETE CASCADE,
    source_mode             VARCHAR(25)     NOT NULL
                                            CHECK (source_mode IN ('FULL_TEXT_VERIFIED', 'ABSTRACT_ONLY')),
    schema_version          SMALLINT        NOT NULL CHECK (schema_version >= 1),
    prompt_version          VARCHAR(64)     NOT NULL,
    axes_payload            JSONB           NOT NULL,
    verified_axis_count     SMALLINT        NOT NULL DEFAULT 0 CHECK (verified_axis_count BETWEEN 0 AND 6),
    upgrade_pending         BOOLEAN         NOT NULL DEFAULT FALSE,
    model_name              VARCHAR(100)    NOT NULL,
    prompt_tokens           INTEGER         NOT NULL DEFAULT 0 CHECK (prompt_tokens >= 0),
    completion_tokens       INTEGER         NOT NULL DEFAULT 0 CHECK (completion_tokens >= 0),
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_paper_lenses_version UNIQUE (paper_id, source_mode, schema_version, prompt_version)
);

-- Latest lens lookup per paper (GET /api/v1/papers/{paperId}/lens)
CREATE INDEX idx_paper_lenses_paper_created
    ON paper_lenses (paper_id, created_at DESC);

-- Partial index to identify ABSTRACT_ONLY lenses awaiting FULL_TEXT_VERIFIED upgrade
CREATE INDEX idx_paper_lenses_upgrade_pending
    ON paper_lenses (created_at ASC)
    WHERE upgrade_pending = TRUE;
