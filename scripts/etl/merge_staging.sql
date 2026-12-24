-- CiteLens OpenAlex S3 Parquet Idempotent Staging Merge (FR-104, NFR-08)
-- Executed inside load_postgres_copy.sh after \copy into stg_* UNLOGGED tables.

\set ON_ERROR_STOP on

BEGIN;

-- 1. Reconcile redirects (merged_ids)
INSERT INTO paper_id_redirects (old_openalex_id, canonical_openalex_id, merged_date)
SELECT DISTINCT old_openalex_id, canonical_openalex_id, NULLIF(merged_date, '')::DATE
FROM stg_redirects
WHERE old_openalex_id IS NOT NULL
  AND canonical_openalex_id IS NOT NULL
  AND old_openalex_id <> canonical_openalex_id
ON CONFLICT (old_openalex_id) DO UPDATE
SET canonical_openalex_id = EXCLUDED.canonical_openalex_id,
    merged_date = COALESCE(EXCLUDED.merged_date, paper_id_redirects.merged_date),
    applied_at = NOW();

-- Redirect already-stored deprecated papers if their canonical counterpart exists
UPDATE papers p_old
SET merged_into_id = canon.paper_id,
    updated_at = NOW()
FROM paper_id_redirects r
JOIN paper_external_ids old_ext
  ON old_ext.id_type = 'OPENALEX' AND old_ext.external_id = r.old_openalex_id
JOIN paper_external_ids canon
  ON canon.id_type = 'OPENALEX' AND canon.external_id = r.canonical_openalex_id
WHERE p_old.id = old_ext.paper_id
  AND p_old.id <> canon.paper_id
  AND p_old.merged_into_id IS DISTINCT FROM canon.paper_id;

-- 2. Apply soft-exclusion for deleted OpenAlex IDs
UPDATE papers p
SET review_status = 'EXCLUDED_NOISE',
    updated_at = NOW()
FROM stg_deleted d
JOIN paper_external_ids ext
  ON ext.id_type = 'OPENALEX' AND ext.external_id = d.openalex_id
WHERE p.id = ext.paper_id
  AND p.review_status <> 'EXCLUDED_NOISE';

-- 3. Insert strictly new papers and map their OPENALEX external ID atomically
-- Pre-assign sequence IDs explicitly so OPENALEX <-> paper_id mapping never relies on RETURNING order.
CREATE TEMP TABLE tmp_new_papers ON COMMIT DROP AS
SELECT
    nextval(pg_get_serial_sequence('papers', 'id')) AS assigned_id,
    s.*
FROM (
    SELECT DISTINCT ON (openalex_id) *
    FROM stg_papers
    WHERE openalex_id IS NOT NULL
    ORDER BY openalex_id
) s
WHERE NOT EXISTS (
    SELECT 1 FROM paper_external_ids ext
    WHERE ext.id_type = 'OPENALEX' AND ext.external_id = s.openalex_id
);

INSERT INTO papers (
    id, title, abstract_text, published_date, published_year, arxiv_version,
    venue_raw, venue_tier, categories, has_code, primary_repo_url,
    is_open_access, oa_pdf_url, oa_license, citation_count,
    influential_citation_count, citation_acceleration,
    domain_profile, primary_field, primary_subfield, topics,
    document_type, review_status, fwci, cited_by_percentile,
    trust_signals, openalex_updated_date, metrics_synced_at
)
SELECT
    assigned_id,
    title,
    NULLIF(abstract_text, ''),
    NULLIF(published_date, '')::DATE,
    NULLIF(published_year, '')::SMALLINT,
    NULLIF(arxiv_version, '')::SMALLINT,
    NULLIF(venue_raw, ''),
    venue_tier,
    COALESCE(NULLIF(categories, '')::TEXT[], '{}'),
    has_code::BOOLEAN,
    NULLIF(primary_repo_url, ''),
    is_open_access::BOOLEAN,
    NULLIF(oa_pdf_url, ''),
    NULLIF(oa_license, ''),
    citation_count::INTEGER,
    influential_citation_count::INTEGER,
    citation_acceleration::NUMERIC(8, 3),
    domain_profile,
    NULLIF(primary_field, ''),
    NULLIF(primary_subfield, ''),
    COALESCE(NULLIF(topics, '')::TEXT[], '{}'),
    document_type,
    review_status,
    NULLIF(fwci, '')::NUMERIC(8, 3),
    NULLIF(cited_by_percentile, '')::SMALLINT,
    COALESCE(NULLIF(trust_signals, '')::JSONB, '{}'::JSONB),
    NULLIF(openalex_updated_date, '')::DATE,
    NOW()
FROM tmp_new_papers;

INSERT INTO paper_external_ids (paper_id, id_type, external_id)
SELECT assigned_id, 'OPENALEX', openalex_id
FROM tmp_new_papers
ON CONFLICT (id_type, external_id) DO NOTHING;

-- Attach DOI / ARXIV aliases (skip conflicts cleanly)
INSERT INTO paper_external_ids (paper_id, id_type, external_id)
SELECT ext.paper_id, s.id_type, s.external_id
FROM stg_ext_ids s
JOIN paper_external_ids ext
  ON ext.id_type = 'OPENALEX' AND ext.external_id = s.openalex_id
WHERE s.id_type <> 'OPENALEX'
ON CONFLICT (id_type, external_id) DO NOTHING;

-- Update metrics/trust on existing papers when newer or changed
UPDATE papers p
SET citation_count = GREATEST(p.citation_count, s.citation_count::INTEGER),
    citation_acceleration = s.citation_acceleration::NUMERIC(8, 3),
    fwci = COALESCE(NULLIF(s.fwci, '')::NUMERIC(8, 3), p.fwci),
    cited_by_percentile = COALESCE(NULLIF(s.cited_by_percentile, '')::SMALLINT, p.cited_by_percentile),
    openalex_updated_date = GREATEST(p.openalex_updated_date, NULLIF(s.openalex_updated_date, '')::DATE),
    metrics_synced_at = NOW(),
    updated_at = NOW()
FROM stg_papers s
JOIN paper_external_ids ext
  ON ext.id_type = 'OPENALEX' AND ext.external_id = s.openalex_id
WHERE p.id = ext.paper_id
  AND NOT EXISTS (SELECT 1 FROM tmp_new_papers tm WHERE tm.assigned_id = p.id)
  AND (
      p.citation_count <> GREATEST(p.citation_count, s.citation_count::INTEGER)
      OR p.fwci IS DISTINCT FROM COALESCE(NULLIF(s.fwci, '')::NUMERIC(8, 3), p.fwci)
      OR p.openalex_updated_date IS DISTINCT FROM GREATEST(p.openalex_updated_date, NULLIF(s.openalex_updated_date, '')::DATE)
  );

-- 4. Upsert authors & paper_authors
INSERT INTO authors (openalex_author_id, display_name, orcid)
SELECT DISTINCT ON (openalex_author_id)
       openalex_author_id,
       display_name,
       NULLIF(orcid, '')
FROM stg_authors
ORDER BY openalex_author_id
ON CONFLICT (openalex_author_id) DO UPDATE
SET display_name = EXCLUDED.display_name,
    orcid = COALESCE(EXCLUDED.orcid, authors.orcid),
    updated_at = NOW()
WHERE authors.display_name IS DISTINCT FROM EXCLUDED.display_name
   OR (EXCLUDED.orcid IS NOT NULL AND authors.orcid IS DISTINCT FROM EXCLUDED.orcid);

INSERT INTO paper_authors (paper_id, author_id, author_position, is_corresponding)
SELECT ext.paper_id, a.id, s.author_position::SMALLINT, s.is_corresponding::BOOLEAN
FROM stg_paper_authors s
JOIN paper_external_ids ext
  ON ext.id_type = 'OPENALEX' AND ext.external_id = s.openalex_id
JOIN authors a
  ON a.openalex_author_id = s.openalex_author_id
ON CONFLICT (paper_id, author_id) DO NOTHING;

-- 5. Insert citation edges (both endpoints resolved via paper_external_ids -> 0 orphan edges guaranteed)
INSERT INTO citation_edges (citing_paper_id, cited_paper_id, base_edge_score)
SELECT citing_ext.paper_id, cited_ext.paper_id, MAX(s.base_edge_score::REAL)
FROM stg_edges s
JOIN paper_external_ids citing_ext
  ON citing_ext.id_type = 'OPENALEX' AND citing_ext.external_id = s.citing_openalex_id
JOIN paper_external_ids cited_ext
  ON cited_ext.id_type = 'OPENALEX' AND cited_ext.external_id = s.cited_openalex_id
WHERE citing_ext.paper_id <> cited_ext.paper_id
GROUP BY citing_ext.paper_id, cited_ext.paper_id
ON CONFLICT (citing_paper_id, cited_paper_id) DO NOTHING;

-- 6. Update ingestion_sync_watermarks
INSERT INTO ingestion_sync_watermarks (source_name, watermark_type, last_synced_date, rows_processed, notes)
VALUES (
    'openalex_s3_parquet',
    'METADATA',
    (SELECT MAX(NULLIF(openalex_updated_date, '')::DATE) FROM stg_papers),
    (SELECT COUNT(*) FROM tmp_new_papers),
    'Full ETL merge via COPY staging'
)
ON CONFLICT (source_name, watermark_type) DO UPDATE
SET last_synced_date = GREATEST(ingestion_sync_watermarks.last_synced_date, EXCLUDED.last_synced_date),
    rows_processed = ingestion_sync_watermarks.rows_processed + EXCLUDED.rows_processed,
    notes = EXCLUDED.notes,
    updated_at = NOW();

INSERT INTO ingestion_sync_watermarks (source_name, watermark_type, last_synced_date, rows_processed, notes)
VALUES (
    'openalex_s3_parquet',
    'MERGED_IDS',
    (SELECT MAX(NULLIF(merged_date, '')::DATE) FROM stg_redirects),
    (SELECT COUNT(*) FROM stg_redirects),
    'Redirect reconciliation batch'
)
ON CONFLICT (source_name, watermark_type) DO UPDATE
SET last_synced_date = GREATEST(ingestion_sync_watermarks.last_synced_date, EXCLUDED.last_synced_date),
    rows_processed = EXCLUDED.rows_processed,
    notes = EXCLUDED.notes,
    updated_at = NOW();

INSERT INTO ingestion_sync_watermarks (source_name, watermark_type, last_synced_date, rows_processed, notes)
VALUES (
    'openalex_s3_parquet',
    'DELETED_IDS',
    (SELECT MAX(NULLIF(deleted_date, '')::DATE) FROM stg_deleted),
    (SELECT COUNT(*) FROM stg_deleted),
    'Deleted IDs soft-exclusion batch'
)
ON CONFLICT (source_name, watermark_type) DO UPDATE
SET last_synced_date = GREATEST(ingestion_sync_watermarks.last_synced_date, EXCLUDED.last_synced_date),
    rows_processed = EXCLUDED.rows_processed,
    notes = EXCLUDED.notes,
    updated_at = NOW();

DROP TABLE IF EXISTS stg_papers, stg_ext_ids, stg_authors, stg_paper_authors, stg_edges, stg_redirects, stg_deleted;

COMMIT;

SELECT 'papers_total' AS metric, COUNT(*)::TEXT AS value FROM papers
UNION ALL SELECT 'authors_total', COUNT(*)::TEXT FROM authors
UNION ALL SELECT 'paper_authors_total', COUNT(*)::TEXT FROM paper_authors
UNION ALL SELECT 'citation_edges_total', COUNT(*)::TEXT FROM citation_edges
UNION ALL SELECT 'orphan_edges', COUNT(*)::TEXT FROM citation_edges ce
    LEFT JOIN papers p1 ON p1.id = ce.citing_paper_id
    LEFT JOIN papers p2 ON p2.id = ce.cited_paper_id
    WHERE p1.id IS NULL OR p2.id IS NULL
UNION ALL SELECT 'review_' || review_status, COUNT(*)::TEXT FROM papers GROUP BY review_status;
