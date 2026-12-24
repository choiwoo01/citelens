-- @citelens-id: CL-PPR-SQL-004
-- @citelens-feature: paper
-- @citelens-layer: migration
-- @citelens-role: pgvector 버전 안전 갱신 가드, 저자(authors)·paper_authors·OpenAlex 병합 리다이렉트·증분 워터마크 테이블 추가
-- @citelens-reqs: FR-104, FR-404, NFR-08
-- @citelens-doc: docs/code-map/modules/paper/CL-PPR-SQL-004.md
-- @citelens-depends-on: CL-PPR-SQL-003
-- @citelens-db-tables: papers, authors, paper_authors, paper_id_redirects, ingestion_sync_watermarks

-- Upgrade pgvector extension catalog only when installed version is older than the image default
-- (prevents downgrade errors when pinned on pgvector 1.0.0-pg16-trixie; safe on >= 0.8.4 volumes)
DO $$
DECLARE
    installed_ver INT[];
    default_ver   INT[];
BEGIN
    SELECT string_to_array(regexp_replace(installed_version, '[^0-9.].*$', ''), '.')::INT[],
           string_to_array(regexp_replace(default_version, '[^0-9.].*$', ''), '.')::INT[]
    INTO installed_ver, default_ver
    FROM pg_available_extensions
    WHERE name = 'vector';

    IF installed_ver IS NOT NULL AND default_ver IS NOT NULL AND installed_ver < default_ver THEN
        EXECUTE 'ALTER EXTENSION vector UPDATE';
    END IF;
END
$$;

-- Track OpenAlex metadata partition date separately from metric-only syncs (fwci/cited_by_percentile)
ALTER TABLE papers
    ADD COLUMN IF NOT EXISTS openalex_updated_date DATE,
    ADD COLUMN IF NOT EXISTS metrics_synced_at     TIMESTAMPTZ;

-- Canonical authors dimension table for AUTHOR_TRAJECTORY (FR-404)
CREATE TABLE authors (
    id                  BIGSERIAL       PRIMARY KEY,
    openalex_author_id  VARCHAR(64)     NOT NULL UNIQUE,
    display_name        VARCHAR(300)    NOT NULL,
    orcid               VARCHAR(64),
    works_count         INTEGER         NOT NULL DEFAULT 0 CHECK (works_count >= 0),
    cited_by_count      INTEGER         NOT NULL DEFAULT 0 CHECK (cited_by_count >= 0),
    h_index             INTEGER         CHECK (h_index IS NULL OR h_index >= 0),
    created_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

-- Paper-Author join table (position order preserved)
CREATE TABLE paper_authors (
    paper_id            BIGINT          NOT NULL REFERENCES papers(id) ON DELETE CASCADE,
    author_id           BIGINT          NOT NULL REFERENCES authors(id) ON DELETE CASCADE,
    author_position     SMALLINT        NOT NULL CHECK (author_position >= 1),
    is_corresponding    BOOLEAN         NOT NULL DEFAULT FALSE,
    PRIMARY KEY (paper_id, author_id)
);

CREATE INDEX idx_paper_authors_author_id
    ON paper_authors (author_id, paper_id);

-- OpenAlex merged_ids redirect log to maintain graph integrity during S3 delta syncs (FR-104)
CREATE TABLE paper_id_redirects (
    old_openalex_id         VARCHAR(64)     PRIMARY KEY,
    canonical_openalex_id   VARCHAR(64)     NOT NULL,
    merged_date             DATE,
    applied_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_paper_id_redirects_not_self CHECK (old_openalex_id <> canonical_openalex_id)
);

CREATE INDEX idx_paper_id_redirects_canonical
    ON paper_id_redirects (canonical_openalex_id);

-- Incremental sync watermarks separating METADATA vs METRICS_ONLY vs MERGED_IDS vs DELETED_IDS (FR-104)
CREATE TABLE ingestion_sync_watermarks (
    source_name         VARCHAR(64)     NOT NULL,
    watermark_type      VARCHAR(32)     NOT NULL
                                        CHECK (watermark_type IN ('METADATA', 'METRICS_ONLY', 'MERGED_IDS', 'DELETED_IDS')),
    last_synced_date    DATE,
    rows_processed      BIGINT          NOT NULL DEFAULT 0 CHECK (rows_processed >= 0),
    notes               TEXT,
    updated_at          TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    PRIMARY KEY (source_name, watermark_type)
);
