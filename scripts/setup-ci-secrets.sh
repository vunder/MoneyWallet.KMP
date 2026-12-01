#!/usr/bin/env bash
# Sets the GitHub Actions secrets used by .github/workflows/publish-beta.yml. Re-run any time a key changes.
# Needs: gh (logged in as the repo owner), a checkout with the git-ignored secret files in place.
set -euo pipefail
cd "$(dirname "$0")/.."
repo=vunder/MoneyWallet.KMP

# Git-ignored files the builds need, restored verbatim by .github/actions/setup
files=(
  androidApp/gradle.properties composeApp/gradle.properties
  androidApp/moneywallet.android.jks composeApp/moneywallet.android.jks
  androidApp/google-services.json composeApp/google-services.json
  androidApp/agconnect-services.json composeApp/agconnect-services.json
  androidApp/google-play-builds-upload-key.json
  androidApp/huawei-appgallery-builds-upload-key.json
  androidApp/rustore-publish-key.json
  iosApp/Configuration/Secrets.xcconfig
  composeApp/src/desktopMain/resources/embedded.provisionprofile
  composeApp/src/desktopMain/resources/runtime.provisionprofile
)
for f in "${files[@]}"; do [[ -f $f ]] || { echo "missing $f" >&2; missing=1; }; done
[[ -z ${missing:-} ]] || { echo "RuStore key: Console → API → key pair, saved as {\"key_id\": …, \"client_secret\": …}" >&2; exit 1; }
tar cz "${files[@]}" | base64 | gh secret set CI_FILES -R $repo
echo "✔ CI_FILES"

ask() { # ask <secret> <prompt> [file]  — empty answer keeps the current value
  local v; if [[ $2 == *assword* ]]; then read -rsp "$2: " v; echo; else read -rp "$2: " v; fi
  [[ -z $v ]] && { echo "  skipped $1"; return; }
  if [[ ${3:-} == file ]]; then
    case $1 in MAC_CERTS_P12|DEVELOPER_ID_P12) base64 < "${v/#\~/$HOME}" | gh secret set "$1" -R $repo ;;
                *) gh secret set "$1" -R $repo < "${v/#\~/$HOME}" ;; esac
  else gh secret set "$1" -R $repo --body "$v"; fi
  echo "  ✔ $1"
}
echo "App Store Connect → Users and Access → Integrations → Team keys (role: Admin — needed for cloud signing of iOS builds)"
ask ASC_KEY_ID "API key ID"
ask ASC_ISSUER_ID "Issuer ID"
ask ASC_KEY_P8 "Path to AuthKey_*.p8" file
ask ASC_MAC_APP_ID "Mac app's Apple ID (App Store Connect → App Information)"
echo "Keychain Access: export '3rd Party Mac Developer Application' + 'Installer' identities into one .p12"
ask MAC_CERTS_P12 "Path to .p12" file
ask MAC_CERTS_PASSWORD "p12 password"
echo "Desktop DMG: Keychain Access → export 'Developer ID Application' (with its key) as .p12"
ask DEVELOPER_ID_P12 "Path to Developer ID .p12" file
ask DEVELOPER_ID_PASSWORD "p12 password"
echo "Notarization: Apple ID + app-specific password (account.apple.com → Sign-In and Security → App-Specific Passwords)"
ask NOTARIZATION_APPLE_ID "Apple ID email"
ask NOTARIZATION_PASSWORD "App-specific password"
echo "Desktop beta channel server (key must be in the server's authorized_keys)"
ask PUBLISH_SSH "user@host"
ask PUBLISH_DIR "Remote dir served as /files/Distro"
ask PUBLISH_SSH_KEY "Path to private SSH key" file
ask PUBLISH_KNOWN_HOSTS "Path to a known_hosts file with only the server key (ssh-keyscan host > f; verify fingerprint)" file
echo "Done. Run: gh workflow run publish-beta.yml -R $repo"
