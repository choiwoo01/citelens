-- @citelens-id: CL-LNS-SQL-002
-- @citelens-feature: lens
-- @citelens-layer: migration
-- @citelens-role: 다중 논문 Diff Lens(lens_comparisons) 및 저자 관점 진화 궤적(author_trajectories) 테이블 생성
-- @citelens-reqs: FR-403, FR-404, NFR-04, NFR-07
-- @citelens-doc: docs/code-map/modules/lens/CL-LNS-SQL-002.md
-- @citelens-depends-on: CL-LNS-SQL-001, CL-PPR-SQL-004
-- @citelens-db-tables: lens_comparisons, author_trajectories

-- Order-invariant, lens-version-aware synthesis cache for Diff Lens (FR-403, M-04)
CREATE TABLE lens_comparisons (
    id                  BIGSERIAL       PRIMARY KEY,
    comparison_hash     VARCHAR(64)     NOT NULL UNIQUE,
    paper_ids           BIGINT[]        NOT NULL,
    prompt_version      VARCHAR(64)     NOT NULL CHECK (btrim(prompt_version) <> ''),
    schema_version      SMALLINT        NOT NULL DEFAULT 1 CHECK (schema_version >= 1),
    synthesis_json      JSONB           NOT NULL,
    model_name          VARCHAR(100)    NOT NULL CHECK (btrim(model_name) <> ''),
    prompt_tokens       INTEGER         NOT NULL DEFAULT 0 CHECK (prompt_tokens >= 0),
    completion_tokens   INTEGER         NOT NULL DEFAULT 0 CHECK (completion_tokens >= 0),
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_lens_comparisons_hash_hex
        CHECK (comparison_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT chk_lens_comparisons_paper_count
        CHECK (cardinality(paper_ids) BETWEEN 2 AND 5 AND array_position(paper_ids, NULL) IS NULL),
    CONSTRAINT chk_lens_comparisons_synthesis_obj
        CHECK (jsonb_typeof(synthesis_json) = 'object' AND octet_length(synthesis_json::text) <= 65536)
);

CREATE INDEX idx_lens_comparisons_created
    ON lens_comparisons (created_at DESC, id DESC);

-- Chronological author perspective evolution grounded on stored paper_lenses (FR-404, M-04)
CREATE TABLE author_trajectories (
    id                  BIGSERIAL       PRIMARY KEY,
    openalex_author_id  VARCHAR(64)     NOT NULL REFERENCES authors(openalex_author_id) ON DELETE CASCADE,
    prompt_version      VARCHAR(64)     NOT NULL CHECK (btrim(prompt_version) <> ''),
    schema_version      SMALLINT        NOT NULL DEFAULT 1 CHECK (schema_version >= 1),
    source_fingerprint  VARCHAR(64)     NOT NULL,
    paper_ids           BIGINT[]        NOT NULL,
    trajectory_json     JSONB           NOT NULL,
    model_name          VARCHAR(100)    NOT NULL CHECK (btrim(model_name) <> ''),
    prompt_tokens       INTEGER         NOT NULL DEFAULT 0 CHECK (prompt_tokens >= 0),
    completion_tokens   INTEGER         NOT NULL DEFAULT 0 CHECK (completion_tokens >= 0),
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_author_trajectories_author_version
        UNIQUE (openalex_author_id, schema_version, prompt_version),
    CONSTRAINT chk_author_trajectories_author_id
        CHECK (openalex_author_id ~ '^A[0-9]{1,32}$'),
    CONSTRAINT chk_author_trajectories_fingerprint_hex
        CHECK (source_fingerprint ~ '^[0-9a-f]{64}$'),
    CONSTRAINT chk_author_trajectories_paper_count
        CHECK (cardinality(paper_ids) BETWEEN 2 AND 6 AND array_position(paper_ids, NULL) IS NULL),
    CONSTRAINT chk_author_trajectories_payload_obj
        CHECK (jsonb_typeof(trajectory_json) = 'object' AND octet_length(trajectory_json::text) <= 98304)
);

CREATE INDEX idx_author_trajectories_author
    ON author_trajectories (openalex_author_id, created_at DESC, id DESC);
