#!/usr/bin/env bash
set -euo pipefail

URL="http://localhost:8080"
BATCH_SIZE="50"
MAX_BATCHES="20"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --url)
      URL="$2"
      shift 2
      ;;
    --batch-size)
      BATCH_SIZE="$2"
      shift 2
      ;;
    --max-batches)
      MAX_BATCHES="$2"
      shift 2
      ;;
    -h|--help)
      echo "Usage: $0 [--url http://localhost:8080] [--batch-size 50] [--max-batches 20]"
      exit 0
      ;;
    *)
      echo "Unknown option: $1" >&2
      exit 1
      ;;
  esac
done

total_embedded=0
total_failed=0

for ((batch = 1; batch <= MAX_BATCHES; batch++)); do
  RESP="$(curl -fsS -X POST "${URL}/api/v1/admin/embeddings/backfill" \
    -H "Content-Type: application/json" \
    -d "{\"limit\": ${BATCH_SIZE}}")"
  echo "[CiteLens] batch=${batch} ${RESP}"
  read -r scanned embedded failed remaining < <(python3 -c '
import json, sys
d = json.loads(sys.argv[1])
print(d["scanned"], d["embedded"], d["failed"], d["remainingWithoutEmbedding"])
' "${RESP}")
  total_embedded=$((total_embedded + embedded))
  total_failed=$((total_failed + failed))
  if [[ "${scanned}" -eq 0 || "${remaining}" -eq 0 ]]; then
    break
  fi
  if [[ "${embedded}" -eq 0 && "${failed}" -gt 0 ]]; then
    echo "[CiteLens] stopping: entire batch failed (${failed}) — check Gemini logs/quota" >&2
    break
  fi
done

echo "[CiteLens] backfill done: total_embedded=${total_embedded}, total_failed=${total_failed}"
