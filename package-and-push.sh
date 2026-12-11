#!/bin/bash

set -euo pipefail

# Usage: ./package-and-push.sh [-h|--help] [-prod] (--commit | TAG)
#   ORDER MATTERS:
#     1. Optional -prod MUST be first if present.
#     2. THEN EITHER the --commit flag OR one explicit TAG.
#
#   -h, --help     Show this help message and exit
#   -prod          Use production registry (dev-registry.nmbtz.com) & Dockerfile; else dev registry + Dockerfile.dev
#   --commit       Use <shortHash>-<commitDateYYYYMMDD> as the image tag
#   TAG            Explicit image tag (required if --commit not used)
#
# Valid examples:
#   ./package-and-push.sh --commit
#   ./package-and-push.sh v1.0.0
#   ./package-and-push.sh -prod --commit
#   ./package-and-push.sh -prod v1.2.3
#
# Invalid (will error):
#   ./package-and-push.sh            (missing tag/flag)
#   ./package-and-push.sh -prod      (missing second argument)
#   ./package-and-push.sh v1.0.0 --commit  (extra arg / wrong order)
#   ./package-and-push.sh --commit v1.0.0  (extra arg)
#   ./package-and-push.sh --commit -prod   (-prod not first)

IMAGE_NAME="bancassurance-customers-service"
DEV_REGISTRY="registry.digitalocean.com/ipf-softwares"
PROD_REGISTRY="dev-registry.nmbtz.com"


show_usage() {
  echo "" >&2
  echo "Usage: $0 [-h|--help] [-prod] (--commit | TAG)" >&2
  echo "  ORDER: -prod (if used) must come first, then either --commit OR a single TAG" >&2
  echo "  -h, --help    Show this help and exit" >&2
  echo "  -prod         Use production registry ($PROD_REGISTRY) & Dockerfile (default: dev $DEV_REGISTRY + Dockerfile.dev)" >&2
  echo "  --commit      Use <shortHash>-<commitDateYYYYMMDD> as the image tag" >&2
  echo "  TAG           Explicit image tag (required unless using --commit)" >&2
  echo "" >&2
  echo "Valid examples:" >&2
  echo "  $0 --commit" >&2
  echo "  $0 v1.0.0" >&2
  echo "  $0 -prod --commit" >&2
  echo "  $0 -prod v1.2.3" >&2
  echo "" >&2
  echo "Invalid examples:" >&2
  echo "  $0 -prod" >&2
  echo "  $0" >&2
  echo "  $0 v1.0.0 --commit" >&2
  echo "  $0 --commit v1.0.0" >&2
  echo "  $0 --commit -prod" >&2
  echo "" >&2
  exit 1
}

USE_PROD=false
TAG_SOURCE="explicit"
EXPLICIT_TAG=""
USE_COMMIT=false

# Ordered parsing & validation
if [[ $# -eq 0 ]]; then
  echo "[ERROR] Missing arguments." >&2
  show_usage
fi

first="$1"; shift || true

if [[ "$first" == "-h" || "$first" == "--help" ]]; then
  show_usage
fi

if [[ "$first" == "-prod" ]]; then
  USE_PROD=true
  if [[ $# -eq 0 ]]; then
    echo "[ERROR] Missing second argument after -prod (need --commit or <TAG>)." >&2
    show_usage
  fi
  second="$1"; shift || true
  if [[ "$second" == "--commit" ]]; then
    USE_COMMIT=true
  elif [[ "$second" == -* ]]; then
    echo "[ERROR] Unknown option '$second' after -prod." >&2
    show_usage
  else
    EXPLICIT_TAG="$second"
  fi
  # No more args allowed
  if [[ $# -gt 0 ]]; then
    echo "[ERROR] Too many arguments. Only '-prod' plus one of (--commit or <TAG>) allowed." >&2
    show_usage
  fi
else
  # first must be either commit flag or explicit tag
  if [[ "$first" == "--commit" ]]; then
    USE_COMMIT=true
  elif [[ "$first" == -* ]]; then
    echo "[ERROR] Unknown option: $first" >&2
    show_usage
  else
    EXPLICIT_TAG="$first"
  fi
  # no more args allowed
  if [[ $# -gt 0 ]]; then
    echo "[ERROR] Too many arguments. Unexpected extra: $1" >&2
    show_usage
  fi
fi

# Post-parse validation
if $USE_COMMIT && [[ -n "$EXPLICIT_TAG" ]]; then
  echo "[ERROR] Internal parse error: both commit mode and explicit tag set." >&2
  exit 1
fi
if ! $USE_COMMIT && [[ -z "$EXPLICIT_TAG" ]]; then
  echo "[ERROR] Image tag required (or use --commit)." >&2
  show_usage
fi
# Validation End

if $USE_COMMIT; then
  if ! command -v git >/dev/null 2>&1; then
    echo "[ERROR] git is required when using --commit." >&2
    exit 1
  fi
  # Ensure the working tree is perfectly clean (no staged, unstaged, or untracked changes)
  # This avoids producing an image whose contents differ from the referenced commit hash.
  GIT_STATUS_OUTPUT=$(git status --porcelain 2>/dev/null || true)
  if [[ -n "$GIT_STATUS_OUTPUT" ]]; then
    echo "[ERROR] Working tree is not clean. Commit, stash, or clean changes before using --commit." >&2
    echo "[ERROR] The following changes are present:" >&2
    echo "${GIT_STATUS_OUTPUT}" >&2
    echo "[HINT] To see a detailed status run: git status" >&2
    exit 1
  fi
  COMMIT_HASH=$(git rev-parse --short HEAD)
  if [[ -z "$COMMIT_HASH" ]]; then
    echo "[ERROR] Could not determine git commit hash for image tag." >&2
    exit 1
  fi
  COMMIT_DATE=$(git show -s --format=%cd --date=format:%Y%m%d HEAD 2>/dev/null || git log -1 --format=%cd --date=format:%Y%m%d)
  if [[ -z "$COMMIT_DATE" ]]; then
    echo "[ERROR] Could not determine commit date for image tag." >&2
    exit 1
  fi
  IMAGE_TAG="${COMMIT_HASH}-${COMMIT_DATE}"
  echo "[INFO] Using commit-based tag: $IMAGE_TAG (hash=$COMMIT_HASH date=$COMMIT_DATE)"
  TAG_SOURCE="commit"
else
  IMAGE_TAG="$EXPLICIT_TAG"
fi

if $USE_PROD; then
  IMAGE_REGISTRY="$PROD_REGISTRY"
  DOCKERFILE="Dockerfile"
else
  IMAGE_REGISTRY="$DEV_REGISTRY"
  DOCKERFILE="Dockerfile.dev"
fi

FULL_IMAGE_NAME="$IMAGE_REGISTRY/$IMAGE_NAME:$IMAGE_TAG"

# Check for required tools
for cmd in docker bash ./mvnw; do
  if ! command -v ${cmd%% *} >/dev/null 2>&1 && [ ! -x "$cmd" ]; then
    echo "Error: Required command '$cmd' not found or not executable." >&2
    exit 1
  fi
done

# Start overall timer (covers install libs, mvn package, docker build & push)
BUILD_START_TS=$(date +%s)

echo "[INFO] Packaging and pushing: $FULL_IMAGE_NAME"

echo "[INFO] Installing local libraries..."
bash ./install-libs.sh

echo "[INFO] Packaging the project (skipping tests)..."
./mvnw clean package -DskipTests

echo "[INFO] Building Docker image: $FULL_IMAGE_NAME (using $DOCKERFILE)"
if [[ ! -f "$DOCKERFILE" ]]; then
  echo "[ERROR] Expected Dockerfile '$DOCKERFILE' not found." >&2
  exit 1
fi
docker build --platform linux/amd64 -f "$DOCKERFILE" -t "$FULL_IMAGE_NAME" .

echo "[INFO] Pushing Docker image: $FULL_IMAGE_NAME"
docker push "$FULL_IMAGE_NAME"

echo "[SUCCESS] Packaging and pushing completed: $FULL_IMAGE_NAME"

BUILD_END_TS=$(date +%s)
BUILD_SECONDS=$(( BUILD_END_TS - BUILD_START_TS ))

# Simple duration formatting (H:M:S)
format_duration() {
  local total=$1
  local h=$(( total / 3600 ))
  local m=$(( (total % 3600) / 60 ))
  local s=$(( total % 60 ))
  if (( h > 0 )); then
    printf '%02dh:%02dm:%02ds' "$h" "$m" "$s"
  else
    printf '%02dm:%02ds' "$m" "$s"
  fi
}

# Human readable size from bytes
human_size() {
  local bytes=$1
  local units=(B KB MB GB TB)
  local i=0
  while (( bytes > 1024 && i < ${#units[@]}-1 )); do
    bytes=$(( (bytes + 512) / 1024 )) # round
    ((i++))
  done
  echo "${bytes}${units[$i]}"
}

RAW_SIZE_BYTES=$(docker image inspect "$FULL_IMAGE_NAME" --format='{{ .Size }}' 2>/dev/null || echo 0)
HUMAN_SIZE=$(human_size "$RAW_SIZE_BYTES")
BUILD_DURATION_HUMAN=$(format_duration "$BUILD_SECONDS")

echo ""
echo "================ Build Summary ================"
echo " Dockerfile:   $DOCKERFILE"
echo " Image:        $FULL_IMAGE_NAME"
echo " Size:   $HUMAN_SIZE (${RAW_SIZE_BYTES}B)"
echo " Time:   $BUILD_DURATION_HUMAN (${BUILD_SECONDS}s)"
echo "================================================"
echo ""
