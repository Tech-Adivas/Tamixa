# Shared stories

`tamixa-published-stories.json` holds every **published** library story from the content author's local database
(story text, interactive graph, discussion prompts, translations, and the S3 paths of the audio and covers).
It is refreshed and pushed whenever new stories are published.

## Get the stories into your local database

After `git pull`, with Docker Desktop and the `tamixa-postgres` container running:

```bash
./scripts/import-stories.sh shared-stories/tamixa-published-stories.json
```

- Safe to run every time you pull: stories whose title you already have are **skipped**, nothing is changed or deleted.
- New stories get new ids in your database (ids differ between machines).
- Audio and covers are **not** in this file. They stay in S3. Your backend must use the **team S3 bucket**
  (the same `S3_BUCKET` / region in `.env`) for them to play.
- Only touches the local Docker database, never a hosted one.

## Refresh the file (content author)

```bash
rm -f shared-stories/tamixa-published-stories.json
OUT=shared-stories/tamixa-published-stories.json ./scripts/export-stories.sh --published
```
