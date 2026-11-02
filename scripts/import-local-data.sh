#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Tamixa — load a teammate's exported content (from export-local-data.sh) into YOUR local stack.
#
#   ./scripts/import-local-data.sh backups/tamixa-data-20261102-160000.tar.gz
#
# Safe by default: before replacing anything it automatically exports your current local data to
# backups/before-import-<time>.tar.gz, so you can always go back:
#   ./scripts/import-local-data.sh backups/before-import-<time>.tar.gz
#
# What it does:
#   1. Backs up your current local data (skip with SKIP_BACKUP=1 — not recommended)
#   2. Replaces the local database with the one in the archive
#   3. Replaces local-s3 files (covers/audio) with the ones in the archive
#
# Only touches the local Docker containers (tamixa-postgres, tamixa-local-s3) — never a hosted database.
# Restart the backend afterwards so caches (Redis) and connections start fresh.
# ---------------------------------------------------------------------------
set -euo pipefail
export MSYS_NO_PATHCONV=1   # Git Bash: don't rewrite container paths like /data

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

PG_CONTAINER="${PG_CONTAINER:-tamixa-postgres}"
S3_CONTAINER="${S3_CONTAINER:-tamixa-local-s3}"
REDIS_CONTAINER="${REDIS_CONTAINER:-tamixa-redis}"
HELPER_IMAGE="${HELPER_IMAGE:-postgres:16-alpine}"

env_value() {
  [ -f "$ROOT/.env" ] || return 0
  { grep -E "^[[:space:]]*$1=" "$ROOT/.env" || true; } | tail -1 | sed -E "s/^[[:space:]]*$1=//; s/^['\"]//; s/['\"]$//; s/\r$//"
}
DB_NAME="$(env_value POSTGRES_DB)"; DB_NAME="${DB_NAME:-araro_kids}"
DB_USER="$(env_value POSTGRES_USER)"; DB_USER="${DB_USER:-postgres}"

log() { printf '➜ %s\n' "$*"; }
die() { printf '✘ %s\n' "$*" >&2; exit 1; }

ARCHIVE="${1:-}"
[ -n "$ARCHIVE" ] || die "Usage: ./scripts/import-local-data.sh <file.tar.gz>"
[ -f "$ARCHIVE" ] || die "File not found: $ARCHIVE"
ARCHIVE="$(cd "$(dirname "$ARCHIVE")" && pwd)/$(basename "$ARCHIVE")"

command -v docker >/dev/null 2>&1 || die "docker not found. Start Docker Desktop first."
docker info >/dev/null 2>&1 || die "Docker engine is not running. Start Docker Desktop first."
docker ps --format '{{.Names}}' | grep -qx "$PG_CONTAINER" \
  || die "$PG_CONTAINER is not running. Start it: docker compose up -d postgres redis local-s3"

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
tar -C "$WORK" -xzf "$ARCHIVE" || die "Could not unpack $ARCHIVE"
[ -f "$WORK/db.dump" ] || die "Archive has no db.dump — was it made by export-local-data.sh?"
[ "$(head -c 5 "$WORK/db.dump")" = "PGDMP" ] || die "db.dump in the archive is not a valid PostgreSQL dump."
[ -f "$WORK/meta.txt" ] && { log "Archive info:"; sed 's/^/    /' "$WORK/meta.txt"; }

# 1. Safety backup of what is here now.
if [ "${SKIP_BACKUP:-0}" != "1" ]; then
  log "Backing up your current local data first…"
  "$ROOT/scripts/export-local-data.sh" "before-import-$(date +%Y%m%d-%H%M%S)" \
    || die "Safety backup failed — nothing was changed."
fi

# 2. Database: recreate it empty, then restore (avoids leftovers / 'already exists' errors).
log "Replacing database '$DB_NAME'…"
docker exec "$PG_CONTAINER" psql -U "$DB_USER" -d postgres -v ON_ERROR_STOP=1 -q \
  -c "select pg_terminate_backend(pid) from pg_stat_activity where datname = '$DB_NAME' and pid <> pg_backend_pid();" \
  -c "drop database if exists \"$DB_NAME\";" \
  -c "create database \"$DB_NAME\";" >/dev/null \
  || die "Could not recreate database (your backup is in backups/)."
# Stream via stdin (no docker cp: Git Bash would hand docker.exe an unconverted /tmp path).
docker exec -i "$PG_CONTAINER" pg_restore -U "$DB_USER" -d "$DB_NAME" --no-owner --no-acl < "$WORK/db.dump" \
  || die "pg_restore reported errors (your previous data is in backups/before-import-*.tar.gz)."

# 3. Covers / audio files.
if [ -f "$WORK/s3.tar" ]; then
  if docker ps -a --format '{{.Names}}' | grep -qx "$S3_CONTAINER"; then
    log "Replacing covers/audio in $S3_CONTAINER…"
    docker stop "$S3_CONTAINER" >/dev/null
    docker run --rm -i --volumes-from "$S3_CONTAINER" "$HELPER_IMAGE" \
      sh -c 'find /data -mindepth 1 -delete && tar -C /data -xf -' < "$WORK/s3.tar" \
      || die "Restoring S3 files failed (your backup is in backups/)."
    docker start "$S3_CONTAINER" >/dev/null
  else
    log "No $S3_CONTAINER container — skipped covers/audio. Run: docker compose up -d local-s3, then import again."
  fi
fi

# Drop cached API responses that may point at the old data.
if docker ps --format '{{.Names}}' | grep -qx "$REDIS_CONTAINER"; then
  docker exec "$REDIS_CONTAINER" redis-cli FLUSHALL >/dev/null 2>&1 || true
fi

STORIES="$(docker exec "$PG_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -tAc \
  "select count(*) from library_stories where deleted_at is null" 2>/dev/null | tr -d '[:space:]' || true)"
printf '✔ Imported. Library stories now: %s\n' "${STORIES:-unknown}"
echo "  Restart the backend so it reconnects (Ctrl+C the bootRun, then start it again)."
