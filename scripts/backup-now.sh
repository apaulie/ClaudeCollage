#!/usr/bin/env bash
# Makes a database dump right now, next to the nightly ones.
set -euo pipefail
cd "$(dirname "$0")/.."
docker compose exec backup sh /usr/local/bin/backup.sh now
