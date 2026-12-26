#!/usr/bin/env bash
# Restores the database from a dump made by the backup job.
#   scripts/restore.sh backups/learning-2027-01-04_0230.dump
# This replaces everything in the database with what is in the dump.
set -euo pipefail
cd "$(dirname "$0")/.."

dump="${1:?Give the path of a .dump file}"
[ -f "$dump" ] || { echo "No such file: $dump" >&2; exit 1; }

read -r -p "Replace the current database with $dump? Type yes: " answer
[ "$answer" = "yes" ] || { echo "Stopped."; exit 1; }

docker compose stop app
docker compose exec -T db pg_restore --clean --if-exists --no-owner -U learning -d learning < "$dump"
docker compose start app
echo "Restored from $dump"
