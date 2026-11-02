#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Tamixa — export your LOCAL content (stories, users, settings + covers/audio) into one file
# so a teammate can see exactly what you see, or so you can keep a safe backup.
#
#   ./scripts/export-local-data.sh                 → backups/tamixa-data-YYYYMMDD-HHMMSS.tar.gz
#   ./scripts/export-local-data.sh my-snapshot     → backups/my-snapshot.tar.gz
#
# Load it on another machine with:  ./scripts/import-local-data.sh backups/<file>.tar.gz
#
# What is inside the archive:
#   db.dump     PostgreSQL custom-format dump of the local database (schema + all rows)
#   s3.tar      contents of the local-s3 container (covers, narration audio, voice files)
#   meta.txt    when/where it was made (no secrets)
#
# What is NOT inside: .env / API keys. Share those separately and securely (never in git or chat).
#
# Needs only Docker Desktop running with the local stack containers (tamixa-postgres, tamixa-local-s3);
# no psql/pg_dump install required. Works in macOS/Linux bash and Git Bash on Windows.
# The archive contains user data (emails, phone numbers): share it only with teammates, never commit it.
# ---------------------------------------------------------------------------
set -euo pipefail
export MSYS_NO_PATHCONV=1   # Git Bash: don't rewrite container paths like /data

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

PG_CONTAINER="${PG_CONTAINER:-tamixa-postgres}"
S3_CONTAINER="${S3_CONTAINER:-tamixa-local-s3}"
HELPER_IMAGE="${HELPER_IMAGE:-postgres:16-alpine}"   # already pulled by the stack; has tar

# Same defaults as docker-compose.yml (POSTGRES_* from .env when set).
env_value() {
  [ -f "$ROOT/.env" ] || return 0
  { grep -E "^[[:space:]]*$1=" "$ROOT/.env" || true; } | tail -1 | sed -E "s/^[[:space:]]*$1=//; s/^['\"]//; s/['\"]$//; s/\r$//"
}
DB_NAME="$(env_value POSTGRES_DB)"; DB_NAME="${DB_NAME:-araro_kids}"
DB_USER="$(env_value POSTGRES_USER)"; DB_USER="${DB_USER:-postgres}"

log() { printf '➜ %s\n' "$*"; }
die() { printf '✘ %s\n' "$*" >&2; exit 1; }

command -v docker >/dev/null 2>&1 || die "docker not found. Start Docker Desktop first."
docker info >/dev/null 2>&1 || die "Docker engine is not running. Start Docker Desktop first."
docker ps --format '{{.Names}}' | grep -qx "$PG_CONTAINER" \
  || die "$PG_CONTAINER is not running. Start it: docker compose up -d postgres redis local-s3"

NAME="${1:-tamixa-data-$(date +%Y%m%d-%H%M%S)}"
NAME="${NAME%.tar.gz}"
OUT_DIR="$ROOT/backups"
OUT="$OUT_DIR/$NAME.tar.gz"
mkdir -p "$OUT_DIR"
[ -e "$OUT" ] && die "$OUT already exists — pick another name."

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

log "Dumping database '$DB_NAME' from $PG_CONTAINER…"
docker exec "$PG_CONTAINER" pg_dump -U "$DB_USER" -d "$DB_NAME" -Fc --no-owner --no-acl > "$WORK/db.dump" \
  || die "pg_dump failed."
[ "$(head -c 5 "$WORK/db.dump")" = "PGDMP" ] || die "Database dump looks invalid."

if docker ps -a --format '{{.Names}}' | grep -qx "$S3_CONTAINER"; then
  log "Copying covers/audio from $S3_CONTAINER…"
  docker run --rm --volumes-from "$S3_CONTAINER" "$HELPER_IMAGE" tar -C /data -cf - . > "$WORK/s3.tar" \
    || die "Copying local S3 files failed."
else
  log "No $S3_CONTAINER container — exporting database only."
fi

STORIES="$(docker exec "$PG_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -tAc \
  "select count(*) from library_stories where deleted_at is null" 2>/dev/null | tr -d '[:space:]' || true)"
{
  echo "created_at=$(date -u +%Y-%m-%dT%H:%M:%SZ)"
  echo "git_branch=$(git rev-parse --abbrev-ref HEAD 2>/dev/null || echo unknown)"
  echo "git_commit=$(git rev-parse --short HEAD 2>/dev/null || echo unknown)"
  echo "database=$DB_NAME"
  echo "library_stories=${STORIES:-unknown}"
} > "$WORK/meta.txt"

tar -C "$WORK" -czf "$OUT" .
log "Contents:"; sed 's/^/    /' "$WORK/meta.txt"
printf '✔ Exported → %s (%s)\n' "${OUT#$ROOT/}" "$(du -h "$OUT" | cut -f1)"
echo "  Teammate loads it with: ./scripts/import-local-data.sh ${OUT#$ROOT/}"
echo "  Contains user data — share privately (Drive/Teams), never commit it."
