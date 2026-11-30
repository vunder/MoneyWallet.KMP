#!/usr/bin/env bash
# Usage: publish-desktop.sh <X.Y.Z> <release|beta>
# Uploads "Money Wallet-X.Y.Z.{dmg,msi}" over scp and rewrites that channel's slot in latest.json.
# Env: PUBLISH_SSH (user@host), PUBLISH_DIR (remote dir served as /files/Distro),
#      BIN_DIR (default composeApp/build/compose/binaries/main-release),
#      INIT_LATEST=1 starts latest.json from scratch (first publish only),
#      DRY_RUN=1 prints commands + new latest.json instead (LATEST_JSON = local input file).
set -euo pipefail
version=${1:-}; channel=${2:-}
[[ $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "version must be X.Y.Z" >&2; exit 1; }
[[ $channel == release || $channel == beta ]] || { echo "channel must be release or beta" >&2; exit 1; }
: "${PUBLISH_SSH:?set PUBLISH_SSH}" "${PUBLISH_DIR:?set PUBLISH_DIR}"
bin=${BIN_DIR:-$(cd "$(dirname "$0")/.." && pwd)/composeApp/build/compose/binaries/main-release}
sub=$([[ $channel == beta ]] && echo beta/ || true)
base="https://money-wallet.net/files/Distro/$sub"
remote="$PUBLISH_SSH:$PUBLISH_DIR/$sub"

do_() { if [[ ${DRY_RUN:-} == 1 ]]; then echo "$*"; else "$@"; fi; }

tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
if [[ ${DRY_RUN:-} == 1 ]]; then cp "${LATEST_JSON:-/dev/null}" "$tmp/latest.json"
elif [[ ${INIT_LATEST:-} != 1 ]]; then
  # Fail rather than wipe the other channel's slot; INIT_LATEST=1 for the very first publish.
  scp "$PUBLISH_SSH:$PUBLISH_DIR/latest.json" "$tmp/latest.json"; fi
[[ -s $tmp/latest.json ]] || echo '{}' > "$tmp/latest.json"

found=0
for pair in macos:dmg windows:msi; do
  os=${pair%:*}; ext=${pair#*:}
  file="$bin/$ext/Money Wallet-$version.$ext"
  [[ -f $file ]] || { echo "skip $os: no $file" >&2; continue; }
  found=1
  do_ scp "$file" "$remote"
  jq --arg c "$channel" --arg os "$os" --arg v "$version" --arg u "${base}Money%20Wallet-$version.$ext" \
    '.[$c][$os] = {version: $v, url: $u}' "$tmp/latest.json" > "$tmp/next" && mv "$tmp/next" "$tmp/latest.json"
done
[[ $found == 1 ]] || { echo "no installers for $version in $bin" >&2; exit 1; }

if [[ ${DRY_RUN:-} == 1 ]]; then cat "$tmp/latest.json"
else scp "$tmp/latest.json" "$PUBLISH_SSH:$PUBLISH_DIR/latest.json"; fi