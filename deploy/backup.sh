#!/bin/sh
# Nightly PostgreSQL dumps for the learning app.
#
# Runs inside the "backup" container. Once a minute it checks the clock, and at
# BACKUP_TIME (24-hour, local time) it writes /backups/learning-YYYY-MM-DD_HHMM.dump
# with pg_dump's compressed custom format, then deletes dumps older than
# BACKUP_KEEP_DAYS. "backup.sh now" makes one dump right away and exits.
set -eu
umask 077  # dumps hold your data: readable by the owner only

BACKUP_TIME="${BACKUP_TIME:-02:30}"
BACKUP_KEEP_DAYS="${BACKUP_KEEP_DAYS:-30}"
DIR=/backups

dump() {
  stamp="$(date +%Y-%m-%d_%H%M)"
  target="$DIR/learning-$stamp.dump"
  tmp="$target.partial"
  if pg_dump --format=custom --no-owner --file="$tmp"; then
    mv "$tmp" "$target"
    echo "$(date '+%F %T') backup written: $target ($(du -h "$target" | cut -f1))"
    find "$DIR" -name 'learning-*.dump' -type f -mtime +"$BACKUP_KEEP_DAYS" -print -delete
  else
    rm -f "$tmp"
    echo "$(date '+%F %T') backup FAILED" >&2
    return 1
  fi
}

mkdir -p "$DIR"

if [ "${1:-}" = "now" ]; then
  dump
  exit $?
fi

echo "Backups run daily at $BACKUP_TIME ($(date +%Z)), kept for $BACKUP_KEEP_DAYS days, in $DIR"
last=""
while true; do
  now="$(date +%H:%M)"
  today="$(date +%F)"
  if [ "$now" = "$BACKUP_TIME" ] && [ "$last" != "$today" ]; then
    dump || true
    last="$today"
  fi
  sleep 30
done
