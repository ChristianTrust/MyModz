#!/usr/bin/env bash
# Installs or updates Christian's Vault Tweaks in $HOME/minecraft-server/mods/.
# Looks up the versioned jar in the latest GitHub release. No jq is required.
set -euo pipefail

API_URL="https://api.github.com/repos/ChristianTrust/MyModz/releases/latest"
DOWNLOAD_PREFIX="https://github.com/ChristianTrust/MyModz/releases/download/"

die() {
  echo "Error: $*" >&2
  exit 1
}

# GitHub returns pretty-printed JSON with one field per line. Release notes are
# escaped inside a single JSON string, so they cannot create separate fields here.
# Prints "<asset name><TAB><browser_download_url>".
parse_with_grep_sed() {
  local json="$1" name url
  local -a names=() urls=()
  mapfile -t names < <(
    grep -E '^[[:space:]]*"name"[[:space:]]*:[[:space:]]*"christians-vault-tweaks-[A-Za-z0-9._+-]+\.jar"[[:space:]]*,?[[:space:]]*$' "$json" |
      sed -E 's/^[[:space:]]*"name"[[:space:]]*:[[:space:]]*"([^"]+)".*/\1/' || true
  )
  if [[ ${#names[@]} -ne 1 ]]; then
    return 1
  fi
  name="${names[0]}"
  mapfile -t urls < <(
    grep -E '^[[:space:]]*"browser_download_url"[[:space:]]*:[[:space:]]*"https://[^"]+"[[:space:]]*,?[[:space:]]*$' "$json" |
      sed -E 's/^[[:space:]]*"browser_download_url"[[:space:]]*:[[:space:]]*"([^"]+)".*/\1/' || true
  )
  local -a matches=()
  for url in "${urls[@]}"; do
    if [[ "$url" == "$DOWNLOAD_PREFIX"* && "${url##*/}" == "$name" ]]; then
      matches+=("$url")
    fi
  done
  if [[ ${#matches[@]} -ne 1 ]]; then
    return 1
  fi
  printf '%s\t%s\n' "$name" "${matches[0]}"
}

# Fallback for compact JSON or other formatting that the line-based parser misses.
parse_with_python() {
  local json="$1"
  command -v python3 >/dev/null 2>&1 || return 1
  python3 - "$json" "$DOWNLOAD_PREFIX" <<'PY'
import json, re, sys

try:
    with open(sys.argv[1], encoding="utf-8") as f:
        release = json.load(f)
    matches = []
    for asset in release.get("assets", []):
        name = asset.get("name")
        url = asset.get("browser_download_url")
        if isinstance(name, str) and re.fullmatch(r"christians-vault-tweaks-[A-Za-z0-9._+-]+\.jar", name):
            if not isinstance(url, str) or not url.startswith(sys.argv[2]) or url.rsplit("/", 1)[-1] != name:
                sys.exit(1)
            matches.append((name, url))
    if len(matches) != 1:
        sys.exit(1)
    print(matches[0][0] + "\t" + matches[0][1])
except Exception:
    sys.exit(1)
PY
}

find_asset() {
  local json="$1"
  parse_with_grep_sed "$json" || parse_with_python "$json"
}

main() {
  : "${HOME:?HOME is not set}"
  local mods="$HOME/minecraft-server/mods"
  local work asset name url tmp old
  work="$(mktemp -d)"
  WORK_DIR="$work"
  TMP_JAR=""
  trap 'rm -rf -- "$WORK_DIR"; if [[ -n "$TMP_JAR" ]]; then rm -f -- "$TMP_JAR"; fi' EXIT

  if ! curl -fsSL --connect-timeout 15 --max-time 60 \
      -H "Accept: application/vnd.github+json" \
      -A "christians-vault-tweaks-updater" \
      -o "$work/release.json" "$API_URL"; then
    die "Could not look up the latest release from $API_URL. Existing jars were not changed."
  fi

  if ! asset="$(find_asset "$work/release.json")"; then
    die "Could not find a single christians-vault-tweaks-<version>.jar asset in the latest release. Existing jars were not changed."
  fi
  IFS=$'\t' read -r name url <<< "$asset"

  if [[ ! "$name" =~ ^christians-vault-tweaks-[A-Za-z0-9._+-]+\.jar$ ]]; then
    die "Unexpected asset name: $name. Existing jars were not changed."
  fi
  if [[ "$url" != "$DOWNLOAD_PREFIX"* || "$url" =~ [[:space:]] ]]; then
    die "Unexpected download URL: $url. Existing jars were not changed."
  fi

  if [[ -f "$mods/$name" ]]; then
    echo "$mods/$name is already installed. Nothing to do."
    exit 0
  fi

  # Download outside the mods folder so a failed download cannot touch it.
  tmp="$work/$name"
  echo "Downloading $name"
  if ! curl -fsSL --connect-timeout 15 --max-time 300 \
      -A "christians-vault-tweaks-updater" \
      -o "$tmp" "$url"; then
    die "Download of $url failed. Existing jars were not changed."
  fi
  if [[ ! -s "$tmp" ]]; then
    die "Downloaded file for $name is empty. Existing jars were not changed."
  fi

  mkdir -p -- "$mods"
  # Stage inside the mods folder under a non-.jar name, then move atomically.
  TMP_JAR="$(mktemp "$mods/.christians-vault-tweaks-download.XXXXXX")"
  cp -- "$tmp" "$TMP_JAR"
  chmod 644 -- "$TMP_JAR"
  mv -f -- "$TMP_JAR" "$mods/$name"
  TMP_JAR=""

  shopt -s nullglob
  for old in "$mods"/christians-vault-tweaks-*.jar; do
    if [[ "${old##*/}" != "$name" ]]; then
      rm -f -- "$old"
      echo "Removed $old"
    fi
  done
  for old in "$mods"/vaultpause.jar "$mods"/vaultpause-*.jar; do
    if [[ -e "$old" || -L "$old" ]]; then
      rm -f -- "$old"
      echo "Removed $old"
    fi
  done

  echo "Installed $mods/$name. Restart the server to load it."
}

if [[ "${BASH_SOURCE[0]}" == "$0" ]]; then
  main "$@"
fi
