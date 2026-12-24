#!/usr/bin/env bash
set -euo pipefail

# Export curated demo DB (default: citelens, 333 real papers) into a compact gzip dump for Neon 1 GB free tier (ADR-017).
SOURCE_DB="${1:-citelens}"
OUT_FILE="${2:-data/demo-subset-neon.sql.gz}"
PG_USER="${POSTGRES_USER:-citelens}"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
TARGET_PATH="${ROOT_DIR}/${OUT_FILE}"
if [[ "${OUT_FILE}" = /* ]]; then
  TARGET_PATH="${OUT_FILE}"
fi
mkdir -p "$(dirname "${TARGET_PATH}")"

echo "Exporting '${SOURCE_DB}' (schema + data, clean/if-exists, no owner/privileges) -> ${TARGET_PATH}"
docker compose exec -T postgres pg_dump \
  -U "${PG_USER}" \
  -d "${SOURCE_DB}" \
  --no-owner \
  --no-privileges \
  --clean \
  --if-exists \
  | gzip -9 > "${TARGET_PATH}"

COMP_BYTES="$(stat -c%s "${TARGET_PATH}")"
COMP_MB="$(awk "BEGIN {printf \"%.2f\", ${COMP_BYTES}/1048576}")"
DB_BYTES="$(docker compose exec -T postgres psql -U "${PG_USER}" -d "${SOURCE_DB}" -tAc "SELECT pg_database_size('${SOURCE_DB}');")"
DB_MB="$(awk "BEGIN {printf \"%.2f\", ${DB_BYTES}/1048576}")"
echo "Done: compressed=${COMP_MB} MiB (${COMP_BYTES} bytes), live_db_size=${DB_MB} MiB (Neon Free cap: 1024 MiB)"
