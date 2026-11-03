#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Tamixa — copy everything stored in the LOCAL S3 mock (tamixa-local-s3: voice recordings, covers,
# narration audio, timings) into a real AWS S3 bucket, keeping the same object keys.
#
# The database stores only object keys (voices/{parentId}/..., stories/...), never the endpoint, so after
# this copy the backend finds every file in AWS once .env points at AWS (see "Switch" below).
#
#   ./scripts/migrate-local-s3-to-aws.sh --dry-run   → list what would be uploaded, upload nothing
#   ./scripts/migrate-local-s3-to-aws.sh             → copy files missing in AWS (keys already in AWS are kept)
#   ./scripts/migrate-local-s3-to-aws.sh --overwrite → also replace files whose key already exists in AWS
#
# Reads from .env (never printed):
#   AWS_ACCESS_KEY_ID, AWS_SECRET_ACCESS_KEY   real AWS credentials
#   S3_BUCKET, S3_REGION                       the AWS bucket and its region
# Optional env:
#   LOCAL_S3_BUCKET   bucket name inside the local mock (default tamixa-audio)
#
# Local files are NOT deleted, so going back is just restoring the S3_ENDPOINT lines in .env.
# Needs only Docker Desktop with tamixa-local-s3 running; works in Git Bash on Windows.
#
# Switch the backend to AWS afterwards: in .env remove (or comment out) S3_ENDPOINT, S3_ENDPOINT_ACCESS_KEY
# and S3_ENDPOINT_SECRET_KEY, then restart the backend. Its startup log should say
# "S3 client configured: bucket=<yours> region=<yours> (explicit credentials)".
# ---------------------------------------------------------------------------
set -euo pipefail
export MSYS_NO_PATHCONV=1   # Git Bash: don't rewrite container paths like /data

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

S3_CONTAINER="${S3_CONTAINER:-tamixa-local-s3}"
AWS_CLI_IMAGE="${AWS_CLI_IMAGE:-amazon/aws-cli:2.17.0}"
STAGING_VOLUME="tamixa-s3-migration"
LOCAL_BUCKET="${LOCAL_S3_BUCKET:-tamixa-audio}"
DRY_RUN=""
OVERWRITE=""
for arg in "$@"; do
  case "$arg" in
    --dry-run) DRY_RUN="--dryrun" ;;
    # Replace files whose key already exists in the AWS bucket. Without it they are left alone: the team bucket is
    # shared with other databases, where the same key (e.g. stories/71/...) can be a different story.
    --overwrite) OVERWRITE=1 ;;
    *) printf '✘ Unknown option %s (use --dry-run and/or --overwrite)\n' "$arg" >&2; exit 1 ;;
  esac
done

env_value() {
  [ -f "$ROOT/.env" ] || return 0
  { grep -E "^[[:space:]]*$1=" "$ROOT/.env" || true; } | tail -1 | sed -E "s/^[[:space:]]*$1=//; s/^['\"]//; s/['\"]$//; s/\r$//"
}

log() { printf '➜ %s\n' "$*"; }
die() { printf '✘ %s\n' "$*" >&2; exit 1; }

AWS_ACCESS_KEY_ID="${AWS_ACCESS_KEY_ID:-$(env_value AWS_ACCESS_KEY_ID)}"
AWS_SECRET_ACCESS_KEY="${AWS_SECRET_ACCESS_KEY:-$(env_value AWS_SECRET_ACCESS_KEY)}"
DEST_BUCKET="${S3_BUCKET:-$(env_value S3_BUCKET)}"
DEST_REGION="${S3_REGION:-$(env_value S3_REGION)}"

[ -n "$AWS_ACCESS_KEY_ID" ] && [ -n "$AWS_SECRET_ACCESS_KEY" ] \
  || die "AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY missing in .env"
[ -n "$DEST_BUCKET" ] || die "S3_BUCKET missing in .env (your AWS bucket name)"
[ -n "$DEST_REGION" ] || die "S3_REGION missing in .env (e.g. ap-south-1)"
[[ "$DEST_BUCKET" == arn:* ]] && die "S3_BUCKET is an access point ARN; this script needs a plain bucket name"

command -v docker >/dev/null 2>&1 || die "docker not found. Start Docker Desktop first."
docker info >/dev/null 2>&1 || die "Docker engine is not running. Start Docker Desktop first."
docker ps --format '{{.Names}}' | grep -qx "$S3_CONTAINER" \
  || die "$S3_CONTAINER is not running. Start it: docker compose up -d local-s3"

# Credentials go to the container as environment variables (not command-line arguments), so they never
# show up in the process list or this script's output.
export AWS_ACCESS_KEY_ID AWS_SECRET_ACCESS_KEY
aws_local() {   # talks to the local mock only; dummy keys so real ones are never sent to it
  docker run --rm --network "container:$S3_CONTAINER" -v "$STAGING_VOLUME:/data" \
    -e AWS_ACCESS_KEY_ID=local-dev -e AWS_SECRET_ACCESS_KEY=local-dev-secret -e AWS_DEFAULT_REGION=us-east-1 \
    "$AWS_CLI_IMAGE" --endpoint-url http://localhost:9090 "$@"
}
aws_real() {
  docker run --rm -v "$STAGING_VOLUME:/data" \
    -e AWS_ACCESS_KEY_ID -e AWS_SECRET_ACCESS_KEY -e AWS_DEFAULT_REGION="$DEST_REGION" \
    "$AWS_CLI_IMAGE" "$@"
}
count_objects() { grep -cv '^\s*$' || true; }

log "Checking AWS access to s3://$DEST_BUCKET ($DEST_REGION)…"
aws_real s3api head-bucket --bucket "$DEST_BUCKET" >/dev/null \
  || die "Can't reach s3://$DEST_BUCKET with these keys. Check the bucket name, region and IAM permissions."

log "Counting files in the local mock (bucket $LOCAL_BUCKET)…"
LOCAL_COUNT="$(aws_local s3 ls "s3://$LOCAL_BUCKET" --recursive | count_objects)"
log "Local files: $LOCAL_COUNT (voices: $(aws_local s3 ls "s3://$LOCAL_BUCKET/voices/" --recursive | count_objects))"
[ "$LOCAL_COUNT" -gt 0 ] || die "Local bucket $LOCAL_BUCKET is empty — nothing to migrate (wrong LOCAL_S3_BUCKET?)"

docker volume create "$STAGING_VOLUME" >/dev/null
trap 'docker volume rm "$STAGING_VOLUME" >/dev/null 2>&1 || true' EXIT

log "Downloading from the local mock…"
aws_local s3 sync "s3://$LOCAL_BUCKET" /data --only-show-errors

EXCLUDES=()
if [ -z "$OVERWRITE" ]; then
  LOCAL_KEYS="$(aws_local s3 ls "s3://$LOCAL_BUCKET" --recursive | awk '{print $4}')"
  AWS_KEYS="$(aws_real s3 ls "s3://$DEST_BUCKET" --recursive | awk '{print $4}')"
  EXISTING="$(comm -12 <(sort <<<"$LOCAL_KEYS") <(sort <<<"$AWS_KEYS") | grep -v '^\s*$' || true)"
  if [ -n "$EXISTING" ]; then
    log "Keeping $(count_objects <<<"$EXISTING") file(s) that already exist in AWS (re-run with --overwrite to replace them):"
    while IFS= read -r key; do printf '    %s\n' "$key"; EXCLUDES+=(--exclude "$key"); done <<<"$EXISTING"
  fi
fi

log "Uploading to s3://$DEST_BUCKET ${DRY_RUN:+(dry run, nothing is uploaded)}…"
# SSE-S3 encryption at rest: voice recordings are personal (biometric) data.
aws_real s3 sync /data "s3://$DEST_BUCKET" --sse AES256 --no-progress $DRY_RUN "${EXCLUDES[@]}"
[ -n "$DRY_RUN" ] && { log "Dry run done."; exit 0; }

log "Verifying…"
MISSING="$(aws_real s3 sync /data "s3://$DEST_BUCKET" --dryrun "${EXCLUDES[@]}" | count_objects)"
AWS_COUNT="$(aws_real s3 ls "s3://$DEST_BUCKET" --recursive | count_objects)"
[ "$MISSING" -eq 0 ] || die "$MISSING file(s) still differ in AWS — re-run the script."
log "Done: $(( LOCAL_COUNT - ${#EXCLUDES[@]} / 2 )) file(s) copied/up to date in s3://$DEST_BUCKET, $(( ${#EXCLUDES[@]} / 2 )) kept as they were (bucket now holds $AWS_COUNT)."
log "Next: remove the S3_ENDPOINT* lines from .env and restart the backend."
