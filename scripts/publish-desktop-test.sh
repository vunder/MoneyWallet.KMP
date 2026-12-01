#!/usr/bin/env bash
# Dry-run check for scripts/publish-desktop.sh: upload paths + latest.json for both channels.
set -euo pipefail
here=$(cd "$(dirname "$0")/.." && pwd)
t=$(mktemp -d); trap 'rm -rf "$t"' EXIT
mkdir -p "$t/dmg" "$t/msi"
touch "$t/dmg/Money Wallet-1.5.0.dmg" "$t/msi/Money Wallet-1.5.0.msi"
echo '{"release":{"windows":{"version":"1.4.2","url":"https://money-wallet.net/files/Distro/Money%20Wallet-1.4.2.msi"}}}' > "$t/latest.json"
run() { DRY_RUN=1 BIN_DIR="$t" LATEST_JSON="$t/latest.json" PUBLISH_SSH=u@h PUBLISH_DIR=/srv/Distro "$here/scripts/publish-desktop.sh" "$@"; }

out=$(run 1.5.0 beta)
grep -qF "scp $t/dmg/Money Wallet-1.5.0.dmg u@h:/srv/Distro/beta/" <<<"$out"
grep -qF "scp $t/msi/Money Wallet-1.5.0.msi u@h:/srv/Distro/beta/" <<<"$out"
json=$(sed -n '/^{/,/^}/p' <<<"$out")
[ "$(jq -r .beta.macos.url <<<"$json")" = "https://money-wallet.net/files/Distro/beta/Money%20Wallet-1.5.0.dmg" ]
[ "$(jq -r .beta.windows.version <<<"$json")" = "1.5.0" ]
[ "$(jq -r .release.windows.version <<<"$json")" = "1.4.2" ]

out=$(run 1.5.0 release)
grep -qF "u@h:/srv/Distro/" <<<"$out"
if grep -q "/beta/" <<<"$out"; then exit 1; fi
json=$(sed -n '/^{/,/^}/p' <<<"$out")
[ "$(jq -r .release.windows.url <<<"$json")" = "https://money-wallet.net/files/Distro/Money%20Wallet-1.5.0.msi" ]
[ "$(jq -r .release.macos.version <<<"$json")" = "1.5.0" ]

if run 1.5 beta >/dev/null 2>&1; then exit 1; fi
if run 1.5.0 alpha >/dev/null 2>&1; then exit 1; fi
echo OK
