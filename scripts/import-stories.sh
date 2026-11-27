#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Tamixa — ADD stories exported with ./scripts/export-stories.sh to YOUR local database.
#
#   ./scripts/import-stories.sh backups/stories-20261127-180000.json
#
# Safe: nothing existing is changed or deleted. Each story gets a new id in your database (ids differ between
# databases) together with its translations. A story whose title you already have is skipped, so running the
# same file twice adds nothing. All stories go in one transaction: if one fails, none are added.
#
# Audio and covers are not copied: they stay in S3, at the paths saved in each story. Your backend must use the
# same S3 bucket as the person who exported them (e.g. the team bucket) for them to play.
# Only touches the local Docker container (tamixa-postgres) — never a hosted database.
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

FILE="${1:-}"
[ -n "$FILE" ] && [ -f "$FILE" ] || die "Usage: ./scripts/import-stories.sh <file from export-stories.sh>"
grep -q '"tamixa-stories-v1"' "$FILE" || die "$FILE is not a story export (format tamixa-stories-v1)."
docker ps --format '{{.Names}}' | grep -qx "$PG_CONTAINER" || die "$PG_CONTAINER is not running. Start Docker Desktop and the stack."

TMP="/tmp/tamixa-stories-import-$$.json"
docker cp "$FILE" "$PG_CONTAINER:$TMP" >/dev/null
trap 'docker exec "$PG_CONTAINER" rm -f "$TMP" >/dev/null 2>&1 || true' EXIT

log "Adding stories from $FILE…"
# Columns are matched by name, so an export from a slightly older or newer schema still imports: columns this
# database doesn't have are ignored, and ones missing from the file get their default value.
docker exec "$PG_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -v ON_ERROR_STOP=1 -q -c "
do \$\$
declare
  doc jsonb := pg_read_file('$TMP')::jsonb;
  item jsonb; story jsonb; tr jsonb;
  cols text; new_id bigint; added int := 0; skipped int := 0;
begin
  for item in select * from jsonb_array_elements(doc->'stories') loop
    story := item->'story';
    if exists (select 1 from library_stories where deleted_at is null and lower(title) = lower(story->>'title')) then
      raise notice 'skipped (title already here): %', story->>'title';
      skipped := skipped + 1;
      continue;
    end if;
    select string_agg(quote_ident(c.column_name), ', ' order by c.ordinal_position) into cols
      from information_schema.columns c
      where c.table_schema = 'public' and c.table_name = 'library_stories' and c.column_name <> 'id'
        and story ? c.column_name and story->c.column_name <> 'null'::jsonb;
    execute format('insert into library_stories (%s) select %s from jsonb_populate_record(null::library_stories, \$1) returning id', cols, cols)
      into new_id using story;
    for tr in select * from jsonb_array_elements(item->'translations') loop
      tr := jsonb_set(tr, '{master_story_id}', to_jsonb(new_id));
      select string_agg(quote_ident(c.column_name), ', ' order by c.ordinal_position) into cols
        from information_schema.columns c
        where c.table_schema = 'public' and c.table_name = 'story_translations' and c.column_name <> 'id'
          and tr ? c.column_name and tr->c.column_name <> 'null'::jsonb;
      execute format('insert into story_translations (%s) select %s from jsonb_populate_record(null::story_translations, \$1)', cols, cols)
        using tr;
    end loop;
    raise notice 'added: % (was id %, now id %)', story->>'title', story->>'id', new_id;
    added := added + 1;
  end loop;
  raise notice 'done: % added, % skipped', added, skipped;
end
\$\$;" 2>&1 | sed -E 's/^NOTICE: +/    /'

printf '✔ Import finished. Restart the backend (or wait a minute) so the app sees the new stories.\n'
