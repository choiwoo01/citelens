#!/usr/bin/env bash
set -euo pipefail

# Safe default: NEVER mutates the curated 333-paper `citelens` demo database unless --db citelens is explicitly passed.
TARGET_DB="citelens_scale"
INPUT_DIR="data/openalex-etl"
MODE="full"
PG_USER="${POSTGRES_USER:-citelens}"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --db) TARGET_DB="$2"; shift 2 ;;
    --input-dir) INPUT_DIR="$2"; shift 2 ;;
    --mode) MODE="$2"; shift 2 ;;
    *) echo "Unknown argument: $1" >&2; exit 2 ;;
  esac
done

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
MIG_DIR="${ROOT_DIR}/backend/src/main/resources/db/migration"
IN_DIR="${ROOT_DIR}/${INPUT_DIR}"
if [[ "${INPUT_DIR}" = /* ]]; then
  IN_DIR="${INPUT_DIR}"
fi

psql_exec() {
  docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U "${PG_USER}" -d "$1" "${@:2}"
}

ensure_target_db() {
  local exists
  exists="$(docker compose exec -T postgres psql -U "${PG_USER}" -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '${TARGET_DB}'")"
  if [[ "${exists}" != "1" ]]; then
    echo "Creating database '${TARGET_DB}' and applying schema migrations (V*.sql)..."
    docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U "${PG_USER}" -d postgres -c "CREATE DATABASE ${TARGET_DB};"
    for sql_file in $(ls "${MIG_DIR}"/V*.sql | sort -V); do
      echo "  applying $(basename "${sql_file}")"
      psql_exec "${TARGET_DB}" < "${sql_file}" >/dev/null
    done
  fi
}

START_NS="$(date +%s%N)"
ensure_target_db

if [[ "${MODE}" == "metrics-only" ]]; then
  psql_exec "${TARGET_DB}" <<'SQL'
DROP TABLE IF EXISTS stg_metrics;
CREATE UNLOGGED TABLE stg_metrics (
    openalex_id           TEXT,
    citation_count        TEXT,
    fwci                  TEXT,
    cited_by_percentile   TEXT,
    openalex_updated_date TEXT
);
SQL
  psql_exec "${TARGET_DB}" -c "\copy stg_metrics FROM STDIN WITH (FORMAT csv, HEADER true)" < "${IN_DIR}/metrics.csv"
  psql_exec "${TARGET_DB}" <<'SQL'
BEGIN;
UPDATE papers p
SET citation_count = GREATEST(p.citation_count, s.citation_count::INTEGER),
    fwci = COALESCE(NULLIF(s.fwci, '')::NUMERIC(8, 3), p.fwci),
    cited_by_percentile = COALESCE(NULLIF(s.cited_by_percentile, '')::SMALLINT, p.cited_by_percentile),
    metrics_synced_at = NOW(),
    updated_at = NOW()
FROM stg_metrics s
JOIN paper_external_ids ext
  ON ext.id_type = 'OPENALEX' AND ext.external_id = s.openalex_id
WHERE p.id = ext.paper_id;

INSERT INTO ingestion_sync_watermarks (source_name, watermark_type, last_synced_date, rows_processed, notes)
VALUES (
    'openalex_s3_parquet',
    'METRICS_ONLY',
    (SELECT MAX(NULLIF(openalex_updated_date, '')::DATE) FROM stg_metrics),
    (SELECT COUNT(*) FROM stg_metrics),
    'Metric-only sync bypassing updated_date omission'
)
ON CONFLICT (source_name, watermark_type) DO UPDATE
SET last_synced_date = GREATEST(ingestion_sync_watermarks.last_synced_date, EXCLUDED.last_synced_date),
    rows_processed = EXCLUDED.rows_processed,
    updated_at = NOW();
DROP TABLE stg_metrics;
COMMIT;
SQL
else
  psql_exec "${TARGET_DB}" <<'SQL'
DROP TABLE IF EXISTS stg_papers, stg_ext_ids, stg_authors, stg_paper_authors, stg_edges, stg_redirects, stg_deleted;
CREATE UNLOGGED TABLE stg_papers (
    openalex_id TEXT, title TEXT, abstract_text TEXT, published_date TEXT, published_year TEXT,
    arxiv_version TEXT, venue_raw TEXT, venue_tier TEXT, categories TEXT, has_code TEXT,
    primary_repo_url TEXT, is_open_access TEXT, oa_pdf_url TEXT, oa_license TEXT,
    citation_count TEXT, influential_citation_count TEXT, citation_acceleration TEXT,
    domain_profile TEXT, primary_field TEXT, primary_subfield TEXT, topics TEXT,
    document_type TEXT, review_status TEXT, fwci TEXT, cited_by_percentile TEXT,
    trust_signals TEXT, openalex_updated_date TEXT
);
CREATE UNLOGGED TABLE stg_ext_ids (openalex_id TEXT, id_type TEXT, external_id TEXT);
CREATE UNLOGGED TABLE stg_authors (openalex_author_id TEXT, display_name TEXT, orcid TEXT);
CREATE UNLOGGED TABLE stg_paper_authors (openalex_id TEXT, openalex_author_id TEXT, author_position TEXT, is_corresponding TEXT);
CREATE UNLOGGED TABLE stg_edges (citing_openalex_id TEXT, cited_openalex_id TEXT, base_edge_score TEXT);
CREATE UNLOGGED TABLE stg_redirects (old_openalex_id TEXT, canonical_openalex_id TEXT, merged_date TEXT);
CREATE UNLOGGED TABLE stg_deleted (openalex_id TEXT, deleted_date TEXT);
SQL

  psql_exec "${TARGET_DB}" -c "\copy stg_papers FROM STDIN WITH (FORMAT csv, HEADER true)" < "${IN_DIR}/papers.csv"
  psql_exec "${TARGET_DB}" -c "\copy stg_ext_ids FROM STDIN WITH (FORMAT csv, HEADER true)" < "${IN_DIR}/paper_external_ids.csv"
  psql_exec "${TARGET_DB}" -c "\copy stg_authors FROM STDIN WITH (FORMAT csv, HEADER true)" < "${IN_DIR}/authors.csv"
  psql_exec "${TARGET_DB}" -c "\copy stg_paper_authors FROM STDIN WITH (FORMAT csv, HEADER true)" < "${IN_DIR}/paper_authors.csv"
  psql_exec "${TARGET_DB}" -c "\copy stg_edges FROM STDIN WITH (FORMAT csv, HEADER true)" < "${IN_DIR}/citation_edges.csv"
  psql_exec "${TARGET_DB}" -c "\copy stg_redirects FROM STDIN WITH (FORMAT csv, HEADER true)" < "${IN_DIR}/redirects.csv"
  psql_exec "${TARGET_DB}" -c "\copy stg_deleted FROM STDIN WITH (FORMAT csv, HEADER true)" < "${IN_DIR}/deleted_ids.csv"

  psql_exec "${TARGET_DB}" < "${ROOT_DIR}/scripts/etl/merge_staging.sql"
fi

END_NS="$(date +%s%N)"
ELAPSED_MS="$(( (END_NS - START_NS) / 1000000 ))"
echo "COPY load finished on db='${TARGET_DB}' mode='${MODE}' elapsed_ms=${ELAPSED_MS}"
