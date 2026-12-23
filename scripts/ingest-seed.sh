#!/usr/bin/env bash
set -euo pipefail

URL="http://localhost:8080"
DOMAINS=""
LIMIT="60"
HOPS="1"
MAX_REFS="10"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --url)
      URL="$2"
      shift 2
      ;;
    --domains)
      DOMAINS="$2"
      shift 2
      ;;
    --limit)
      LIMIT="$2"
      shift 2
      ;;
    --hops)
      HOPS="$2"
      shift 2
      ;;
    --max-refs)
      MAX_REFS="$2"
      shift 2
      ;;
    -h|--help)
      echo "Usage: $0 [--url http://localhost:8080] [--domains llm_rag_agent,graph_ir] [--limit 60] [--hops 1] [--max-refs 10]"
      exit 0
      ;;
    *)
      echo "Unknown option: $1" >&2
      exit 1
      ;;
  esac
done

BODY="$(python3 - "$DOMAINS" "$LIMIT" "$HOPS" "$MAX_REFS" <<'PY'
import json, sys
domains_raw, limit, hops, max_refs = sys.argv[1:5]
payload = {
    "limit": int(limit),
    "maxHops": int(hops),
    "maxRefsPerPaper": int(max_refs),
}
domains = [d.strip() for d in domains_raw.split(",") if d.strip()]
if domains:
    payload["domains"] = domains
print(json.dumps(payload))
PY
)"

echo "[CiteLens] POST ${URL}/api/v1/admin/ingest/seed payload=${BODY}" >&2
RESP="$(curl -fsS -X POST "${URL}/api/v1/admin/ingest/seed" \
  -H "Content-Type: application/json" \
  -d "${BODY}")"

if command -v python3 >/dev/null 2>&1; then
  printf '%s\n' "${RESP}" | python3 -m json.tool
else
  printf '%s\n' "${RESP}"
fi
