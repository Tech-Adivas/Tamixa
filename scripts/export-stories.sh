#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Tamixa — export chosen library stories (with their translations) into one JSON file, so a teammate can
# ADD them to their own local database with ./scripts/import-stories.sh. Nothing in their database is replaced.
#
#   ./scripts/export-stories.sh 92 93 96 97 98            → backups/stories-YYYYMMDD-HHMMSS.json
#   ./scripts/export-stories.sh --published               → every PUBLISHED story
#   OUT=backups/solliyadi.json ./scripts/export-stories.sh 92 93 97 98
#
# What is inside: each story's library_stories row (text, interactive graph, audio/cover paths, status …) and its
# story_translations rows. NOT inside: the audio/cover files themselves — they stay in S3. The teammate's backend
# must use the same S3 bucket (e.g. the team bucket) for the audio and covers to play.
#
# Needs only Docker Desktop with the tamixa-postgres container running. Works in Git Bash on Windows.
# ---------------------------------------------------------------------------
set -euo pipefail
export MSYS_NO_PATHCONV=1   # Git Bash: don't rewrite container paths

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

PG_CONTAINER="${PG_CONTAINER:-tamixa-postgres}"
env_value() {
  [ -f "$ROOT/.env" ] || return 0
  { grep -E "^[[:space:]]*$1=" "$ROOT/.env" || true; } | tail -1 | sed -E "s/^[[:space:]]*$1=//; s/^['\"]//; s/['\"]$//; s/\r$//"
}
DB_NAME="${DB_NAME:-$(env_value POSTGRES_DB)}"; DB_NAME="${DB_NAME:-araro_kids}"
DB_USER="$(env_value POSTGRES_USER)"; DB_USER="${DB_USER:-postgres}"

log() { printf '➜ %s\n' "$*"; }
die() { printf '✘ %s\n' "$*" >&2; exit 1; }

[ $# -gt 0 ] || die "Give story ids (e.g. 92 93 97) or --published."
docker ps --format '{{.Names}}' | grep -qx "$PG_CONTAINER" || die "$PG_CONTAINER is not running. Start Docker Desktop and the stack."

if [ "$1" = "--published" ]; then
  WHERE="status = 'PUBLISHED' and deleted_at is null"
else
  for id in "$@"; do [[ "$id" =~ ^[0-9]+$ ]] || die "Not a story id: $id"; done
  WHERE="id in ($(IFS=,; echo "$*")) and deleted_at is null"
fi

OUT="${OUT:-backups/stories-$(date +%Y%m%d-%H%M%S).json}"
mkdir -p "$(dirname "$OUT")"
[ -e "$OUT" ] && die "$OUT already exists — pick another name with OUT=…"

log "Exporting stories ($WHERE)…"
docker exec "$PG_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -v ON_ERROR_STOP=1 -tAq -c "
  select jsonb_build_object(
    'format', 'tamixa-stories-v1',
    'exportedAt', now(),
    'stories', coalesce(jsonb_agg(jsonb_build_object(
      'story', to_jsonb(s),
      'translations', (select coalesce(jsonb_agg(to_jsonb(t) order by t.language), '[]'::jsonb)
                       from story_translations t where t.master_story_id = s.id)
    ) order by s.id), '[]'::jsonb))
  from library_stories s where $WHERE" > "$OUT" || { rm -f "$OUT"; die "Export failed."; }

COUNT="$(docker exec "$PG_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -tAq -c \
  "select count(*) from library_stories where $WHERE" | tr -d '[:space:]')"
[ "${COUNT:-0}" -gt 0 ] || { rm -f "$OUT"; die "No stories matched."; }
docker exec "$PG_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -tAq -c \
  "select '    ' || id || '  ' || status || '  ' || title from library_stories where $WHERE order by id"
printf '✔ Exported %s stories → %s (%s)\n' "$COUNT" "$OUT" "$(du -h "$OUT" | cut -f1)"
echo "  Teammate adds them with: ./scripts/import-stories.sh $OUT"
