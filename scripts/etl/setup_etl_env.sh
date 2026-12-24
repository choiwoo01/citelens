#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
BIN_DIR="${ROOT_DIR}/.venv-etl/bin"
DUCKDB_VERSION="${DUCKDB_VERSION:-v2.0.1}"

mkdir -p "${BIN_DIR}"

if [[ -x "${BIN_DIR}/duckdb" ]]; then
  echo "DuckDB CLI already installed: $("${BIN_DIR}/duckdb" --version)"
  exit 0
fi

TAR_URL="https://github.com/duckdb/duckdb/releases/download/${DUCKDB_VERSION}/duckdb-cli-linux-amd64.tar.gz"
echo "Downloading DuckDB CLI ${DUCKDB_VERSION} from ${TAR_URL}..."
curl -fsSL "${TAR_URL}" | tar -xz -C "${BIN_DIR}"
chmod +x "${BIN_DIR}/duckdb"
"${BIN_DIR}/duckdb" --version
"${BIN_DIR}/duckdb" -c "INSTALL httpfs; LOAD httpfs; SELECT 'httpfs ready' AS status;"
