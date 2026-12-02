#!/usr/bin/env bash
# Usage: release-huawei.sh <X.Y.Z>
# Submits the AppGallery draft (uploaded by Publish beta) for review, after checking it holds that version.
# Env: HUAWEI_KEY (path to huawei-appgallery-builds-upload-key.json), HUAWEI_APP_ID.
set -euo pipefail
version=$1
B=https://connect-api.cloud.huawei.com/api
id=$(jq -er .client_id "$HUAWEI_KEY")
token=$(jq -nc --arg i "$id" --arg s "$(jq -er .client_secret "$HUAWEI_KEY")" '{client_id:$i,client_secret:$s,grant_type:"client_credentials"}' |
  curl -sSf -X POST "$B/oauth2/v1/token" -H 'Content-Type: application/json' -d @- | jq -er .access_token)
H=(-H "Authorization: Bearer $token" -H "client_id: $id")
draft=$(curl -sSf "${H[@]}" "$B/publish/v2/app-info?appId=$HUAWEI_APP_ID" | jq -r '.appInfo.versionNumber // empty')
[[ $draft == "$version" ]] || { echo "AppGallery draft is '$draft', not $version: publish that beta again first" >&2; exit 1; }
for _ in 1 2 3 4 5; do
  out=$(curl -sSf -X POST "${H[@]}" "$B/publish/v2/app-submit?appId=$HUAWEI_APP_ID&releaseType=1")
  code=$(jq -r .ret.code <<<"$out")
  [[ $code == 0 ]] && { echo "AppGallery $version submitted for review"; exit 0; }
  [[ $code == 204144660 ]] || break # build still processing: wait and retry
  sleep 180
done
echo "AppGallery submit failed: $out" >&2; exit 1
