-- @citelens-id: CL-PPR-SQL-002
-- @citelens-feature: paper
-- @citelens-layer: migration
-- @citelens-role: 분야 프로파일·동료심사 다중 신호 상태·FWCI·Topics 컬럼 및 동료심사 전용 부분 인덱스 확장
-- @citelens-reqs: FR-101, FR-102, FR-302, FR-401, NFR-01, NFR-04
-- @citelens-doc: docs/code-map/modules/paper/CL-PPR-SQL-002.md
-- @citelens-depends-on: CL-PPR-SQL-001
-- @citelens-db-tables: papers, paper_external_ids

-- Domain profiles, OpenAlex topics, document type, peer-review trust state, FWCI, and integrity signals (ADR-007, ADR-008)
ALTER TABLE papers
    ADD COLUMN domain_profile       VARCHAR(30)     NOT NULL DEFAULT 'CS_AI'
                                                    CHECK (domain_profile IN ('CS_AI', 'BIOMED_HEALTH', 'GENERAL')),
    ADD COLUMN primary_field        VARCHAR(120),
    ADD COLUMN primary_subfield     VARCHAR(120),
    ADD COLUMN topics               TEXT[]          NOT NULL DEFAULT '{}',
    ADD COLUMN document_type        VARCHAR(30)     NOT NULL DEFAULT 'RESEARCH_ARTICLE'
                                                    CHECK (document_type IN ('RESEARCH_ARTICLE', 'CONFERENCE_MAIN', 'SURVEY_REVIEW', 'WORKSHOP', 'PREPRINT', 'EXCLUDED_NOISE')),
    ADD COLUMN review_status        VARCHAR(25)     NOT NULL DEFAULT 'PREPRINT'
                                                    CHECK (review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED', 'CONCERN_FLAGGED', 'PREPRINT', 'RETRACTED', 'EXCLUDED_NOISE')),
    ADD COLUMN retraction_reason    TEXT,
    ADD COLUMN retraction_notice_doi VARCHAR(200),
    ADD COLUMN fwci                 NUMERIC(8, 3),
    ADD COLUMN cited_by_percentile  SMALLINT        CHECK (cited_by_percentile IS NULL OR (cited_by_percentile BETWEEN 0 AND 100)),
    ADD COLUMN trust_signals        JSONB           NOT NULL DEFAULT '{}'::jsonb;

-- Extend external identifier aliases to support DBLP (CS/AI) and PMID/PMCID (BIOMED_HEALTH)
ALTER TABLE paper_external_ids
    DROP CONSTRAINT IF EXISTS paper_external_ids_id_type_check;

ALTER TABLE paper_external_ids
    ADD CONSTRAINT paper_external_ids_id_type_check
    CHECK (id_type IN ('DOI', 'ARXIV', 'OPENALEX', 'S2', 'DBLP', 'PMID', 'PMCID'));

-- Taxonomy/MeSH array index (FR-101)
CREATE INDEX idx_papers_topics
    ON papers USING GIN (topics);

-- Partial index for peer-reviewed FWCI search & ranking (EXP-01B, ADR-008)
CREATE INDEX idx_papers_peer_reviewed_profile_fwci
    ON papers (domain_profile, published_year DESC, COALESCE(fwci, -1.0) DESC, id DESC)
    WHERE merged_into_id IS NULL
      AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED', 'CONCERN_FLAGGED');

-- Partial index for strict peer-reviewed venue/acceleration search (EXP-01B, NFR-01)
CREATE INDEX idx_papers_peer_reviewed_tier_accel
    ON papers (domain_profile, venue_tier, published_year DESC, citation_acceleration DESC, id DESC)
    WHERE merged_into_id IS NULL
      AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED');

-- Partial GIN full-text index scoped strictly to peer-reviewed papers (EXP-01B)
CREATE INDEX idx_papers_peer_reviewed_fts
    ON papers USING GIN (search_vector)
    WHERE merged_into_id IS NULL
      AND review_status IN ('VERIFIED_HIGH', 'PEER_REVIEWED');

-- Partial index for fast ancestor retraction/concern detection inside WITH RECURSIVE trees (FR-302, EXP-03)
CREATE INDEX idx_papers_integrity_alerts
    ON papers (id, review_status)
    WHERE review_status IN ('RETRACTED', 'CONCERN_FLAGGED');
