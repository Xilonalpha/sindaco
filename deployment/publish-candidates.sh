#!/bin/sh
set -eu
: "${CIVITAS_PROJECT:?authorized project required}"
: "${CIVITAS_DATABASE:?database required}"
cd /opt/civitas/monitoring
exec /opt/civitas/venv/bin/python publish_candidates.py --project "$CIVITAS_PROJECT" --database "$CIVITAS_DATABASE" --apply
