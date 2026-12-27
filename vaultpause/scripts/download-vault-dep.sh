#!/usr/bin/env bash
# Downloads the Vault Hunters mod jar that this project compiles against.
#
# The jar belongs to the Vault Hunters team and must not be committed to this
# repository, so it is fetched from CurseForge into libs/ when needed.
#   CurseForge project 458203, file 10573607
#   CurseForge filename: the_vault-1.18.2-22.0.4-remastered.7307.jar
#   Saved locally as:    libs/the_vault-1.18.2-22.0.4-remastered-7307.jar
#   (the name ForgeGradle's flatDir repository expects)
#
# Usage: scripts/download-vault-dep.sh [--force]
#   Skips the download if libs/ already holds a jar with the expected sha256.
set -euo pipefail

EXPECTED_SHA256="dbc269b6a508d0ca8ecd447e76388adb1f7c9f286770e09347ef5ec1cd01298e"
URL="https://www.curseforge.com/api/v1/mods/458203/files/10573607/download"
FALLBACK_URL="https://mediafilez.forgecdn.net/files/10573/607/the_vault-1.18.2-22.0.4-remastered.7307.jar"

cd "$(dirname "$0")/.."
mkdir -p libs
TARGET="libs/the_vault-1.18.2-22.0.4-remastered-7307.jar"

sha_of() { sha256sum "$1" | cut -d' ' -f1; }

if [[ "${1:-}" != "--force" && -f "$TARGET" ]]; then
  if [[ "$(sha_of "$TARGET")" == "$EXPECTED_SHA256" ]]; then
    echo "$TARGET already present and matches sha256 $EXPECTED_SHA256"
    exit 0
  fi
  echo "$TARGET exists but its sha256 does not match; downloading again" >&2
fi

TMP="$(mktemp libs/.the_vault.download.XXXXXX)"
trap 'rm -f "$TMP"' EXIT

download() {
  echo "Downloading $1"
  curl -fL --retry 3 --retry-delay 5 -A "MyModz-build" -o "$TMP" "$1"
}

if ! download "$URL"; then
  echo "Primary URL failed, trying fallback" >&2
  download "$FALLBACK_URL"
fi

ACTUAL="$(sha_of "$TMP")"
if [[ "$ACTUAL" != "$EXPECTED_SHA256" ]]; then
  echo "sha256 mismatch for downloaded Vault jar" >&2
  echo "  expected: $EXPECTED_SHA256" >&2
  echo "  actual:   $ACTUAL" >&2
  exit 1
fi

mv -f "$TMP" "$TARGET"
trap - EXIT
echo "Saved $TARGET (sha256 $ACTUAL)"
