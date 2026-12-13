#!/usr/bin/env bash
# Usage: promote-desktop.sh
# Promotes the current desktop beta to release: moves the installers named by latest.json's "beta"
# slot from $PUBLISH_DIR/beta to $PUBLISH_DIR and points both "release" and "beta" slots at them.
# Env: PUBLISH_SSH (user@host), PUBLISH_DIR (remote dir served as /files/Distro),
#      DRY_RUN=1 prints commands + new latest.json instead (LATEST_JSON = local input file).
set -euo pipefail
: "${PUBLISH_SSH:?set PUBLISH_SSH}" "${PUBLISH_DIR:?set PUBLISH_DIR}"
base="https://money-wallet.net/files/Distro/"

do_() { if [[ ${DRY_RUN:-} == 1 ]]; then echo "$*"; else "$@"; fi; }

tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
if [[ ${DRY_RUN:-} == 1 ]]; then cp "${LATEST_JSON:?set LATEST_JSON}" "$tmp/latest.json"
else scp "$PUBLISH_SSH:$PUBLISH_DIR/latest.json" "$tmp/latest.json"; fi

found=0
for pair in macos:dmg windows:msi; do
  os=${pair%:*}; ext=${pair#*:}
  version=$(jq -r --arg os "$os" '.beta[$os].version // empty' "$tmp/latest.json")
  [[ -n $version ]] || { echo "skip $os: no beta in latest.json" >&2; continue; }
  [[ $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "bad $os beta version: $version" >&2; exit 1; }
  found=1
  name="Money Wallet-$version.$ext"
  # Idempotent: a rerun finds the file already moved.
  do_ ssh "$PUBLISH_SSH" "cd $(printf %q "$PUBLISH_DIR") && if [ -f $(printf %q "beta/$name") ]; then mv -f $(printf %q "beta/$name") .; else test -f $(printf %q "$name"); fi"
  jq --arg os "$os" --arg v "$version" --arg u "${base}Money%20Wallet-$version.$ext" \
    '.release[$os] = {version: $v, url: $u} | .beta[$os] = {version: $v, url: $u}' \
    "$tmp/latest.json" > "$tmp/next" && mv "$tmp/next" "$tmp/latest.json"
  echo "promoted $os $version" >&2
done
[[ $found == 1 ]] || { echo "no beta installers in latest.json" >&2; exit 1; }

if [[ ${DRY_RUN:-} == 1 ]]; then cat "$tmp/latest.json"
else scp "$tmp/latest.json" "$PUBLISH_SSH:$PUBLISH_DIR/latest.json"; fi
