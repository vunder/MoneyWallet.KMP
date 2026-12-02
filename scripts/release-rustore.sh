#!/usr/bin/env bash
# Usage: release-rustore.sh <version code>
# Publishes the RuStore version that passed moderation (Publish beta uploads it with publishType MANUAL).
# Env: RUSTORE_KEY (path to rustore-publish-key.json: key_id + base64 PKCS#8 client_secret).
set -euo pipefail
code=$1 pkg=ru.alexeystarchikov.moneywallet
API=https://public-api.rustore.ru
key_id=$(jq -er .key_id "$RUSTORE_KEY")
pem=$(mktemp); trap 'rm -f "$pem"' EXIT
printf -- '-----BEGIN PRIVATE KEY-----\n%s\n-----END PRIVATE KEY-----\n' "$(jq -er .client_secret "$RUSTORE_KEY")" > "$pem"
ts=$(date -u +%Y-%m-%dT%H:%M:%S.0000000Z)
sig=$(printf '%s%s' "$key_id" "$ts" | openssl dgst -sha512 -sign "$pem" | openssl base64 -A)
jwe=$(jq -nc --arg k "$key_id" --arg t "$ts" --arg s "$sig" '{keyId:$k,timestamp:$t,signature:$s}' |
  curl -sSf -X POST "$API/public/auth/" -H 'Content-Type: application/json' -d @- | jq -er .body.jwe)
H=(-H "Public-Token: $jwe")
v=$(curl -sSf "${H[@]}" "$API/public/v1/application/$pkg/version?page=0&size=100" |
  jq -c --argjson c "$code" '[.body.content[] | select(.versionCode == $c)][0] // empty')
[[ -n $v ]] || { echo "RuStore has no version with code $code" >&2; exit 1; }
status=$(jq -r .versionStatus <<<"$v")
[[ $status == READY_FOR_PUBLICATION ]] || { echo "RuStore version $code is $status, not READY_FOR_PUBLICATION" >&2; exit 1; }
curl -sSf -X POST "${H[@]}" "$API/public/v1/application/$pkg/version/$(jq -r .versionId <<<"$v")/publish" | jq -e '.code == "OK"' >/dev/null
echo "RuStore $code published"
