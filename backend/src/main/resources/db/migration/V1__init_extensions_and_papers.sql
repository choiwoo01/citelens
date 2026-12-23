-- @citelens-id: CL-PPR-SQL-001
-- @citelens-feature: paper
-- @citelens-layer: migration
-- @citelens-role: pg_trgm 확장 및 papers, paper_external_ids 초기 스키마와 검색·필터 인덱스 생성
-- @citelens-reqs: FR-101, FR-102, NFR-01, NFR-07
-- @citelens-doc: docs/code-map/modules/paper/CL-PPR-SQL-001.md
-- @citelens-depends-on: none
-- @citelens-db-tables: papers, paper_external_ids

-- PostgreSQL 16 extensions for trigram partial matching (EXP-01)
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- Canonical papers table (FR-101, FR-102, NFR-07)
CREATE TABLE papers (
    id                          BIGSERIAL       PRIMARY KEY,
    title                       TEXT            NOT NULL,
    abstract_text               TEXT,
    published_date              DATE,
    published_year              SMALLINT        CHECK (published_year BETWEEN 1900 AND 2100),
    arxiv_version               SMALLINT        CHECK (arxiv_version IS NULL OR arxiv_version >= 1),
    venue_raw                   VARCHAR(300),
    venue_tier                  VARCHAR(20)     NOT NULL DEFAULT 'PREPRINT_ONLY'
                                                CHECK (venue_tier IN ('TOP_CONF', 'TOP_JOURNAL', 'OTHER_VENUE', 'PREPRINT_ONLY')),
    categories                  TEXT[]          NOT NULL DEFAULT '{}',
    has_code                    BOOLEAN         NOT NULL DEFAULT FALSE,
    primary_repo_url            VARCHAR(500),
    is_open_access              BOOLEAN         NOT NULL DEFAULT FALSE,
    oa_pdf_url                  VARCHAR(1000),
    oa_license                  VARCHAR(100),
    citation_count              INTEGER         NOT NULL DEFAULT 0 CHECK (citation_count >= 0),
    influential_citation_count  INTEGER         NOT NULL DEFAULT 0 CHECK (influential_citation_count >= 0),
    citation_acceleration       NUMERIC(8, 3)   NOT NULL DEFAULT 0.000,
    search_vector               TSVECTOR        GENERATED ALWAYS AS (
                                    setweight(to_tsvector('english', coalesce(title, '')), 'A') ||
                                    setweight(to_tsvector('english', coalesce(abstract_text, '')), 'B')
                                ) STORED,
    merged_into_id              BIGINT          REFERENCES papers(id) ON DELETE SET NULL,
    created_at                  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_papers_no_self_merge CHECK (merged_into_id IS NULL OR merged_into_id <> id)
);

-- External identifier alias mapping for preprint/published deduplication (FR-102)
CREATE TABLE paper_external_ids (
    id              BIGSERIAL       PRIMARY KEY,
    paper_id        BIGINT          NOT NULL REFERENCES papers(id) ON DELETE CASCADE,
    id_type         VARCHAR(20)     NOT NULL CHECK (id_type IN ('DOI', 'ARXIV', 'OPENALEX', 'S2')),
    external_id     VARCHAR(200)    NOT NULL,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_paper_external_ids_type_value UNIQUE (id_type, external_id)
);

-- Full-text, trigram partial match, and arXiv category array indexes (EXP-01, NFR-01)
CREATE INDEX idx_papers_search_vector
    ON papers USING GIN (search_vector);

CREATE INDEX idx_papers_title_trgm
    ON papers USING GIN (title gin_trgm_ops);

CREATE INDEX idx_papers_categories
    ON papers USING GIN (categories);

-- Active canonical paper composite partial index for Dry-Run & Keyset paging (EXP-01, EXP-02)
CREATE INDEX idx_papers_active_tier_year_accel
    ON papers (venue_tier, published_year DESC, citation_acceleration DESC, id DESC)
    WHERE merged_into_id IS NULL;

-- Partial index for PRACTICAL_IMPLEMENTATION (has_code = true) presets (EXP-02, NFR-01)
CREATE INDEX idx_papers_active_has_code
    ON papers (published_year DESC, influential_citation_count DESC, id DESC)
    WHERE has_code = TRUE AND merged_into_id IS NULL;

-- Redirect lookup when merging duplicate paper records (FR-102)
CREATE INDEX idx_papers_merged_into_id
    ON papers (merged_into_id)
    WHERE merged_into_id IS NOT NULL;

CREATE INDEX idx_paper_external_ids_paper_id
    ON paper_external_ids (paper_id);
