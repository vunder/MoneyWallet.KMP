#!/usr/bin/env bash
# Usage: release-appstore.sh <IOS|MAC_OS> <X.Y.Z> <build number>
# Attaches the TestFlight build to the App Store version X.Y.Z (created if missing) and submits it for review.
# Env: ASC_KEY_ID, ASC_ISSUER_ID, ASC_KEY_PATH. Needs the version's metadata (what's new, screenshots) complete.
set -euo pipefail
plat=$1 mkt=$2 build_no=$3 bundle=ru.alexeystarchikov.moneywallet
A=https://api.appstoreconnect.apple.com/v1
jwt=$("$(dirname "$0")/asc-jwt.sh")
api() { local m=$1 path=$2; shift 2; curl -sSf --retry 3 -X "$m" -H "Authorization: Bearer $jwt" -H 'Content-Type: application/json' "$A/$path" "$@"; }
get() { local path=$1; shift; api GET "$path" -G "$@"; }

app=$(get apps --data-urlencode "filter[bundleId]=$bundle" | jq -er '.data[0].id')
build=$(get builds --data-urlencode "filter[app]=$app" --data-urlencode "filter[version]=$build_no" \
  --data-urlencode "filter[preReleaseVersion.platform]=$plat" --data-urlencode "filter[processingState]=VALID" | jq -r '.data[0].id // empty')
[[ -n $build ]] || { echo "no valid $plat build $build_no in App Store Connect" >&2; exit 1; }

ver=$(get "apps/$app/appStoreVersions" --data-urlencode "filter[platform]=$plat" --data-urlencode "filter[versionString]=$mkt" | jq -r '.data[0].id // empty')
if [[ -z $ver ]]; then
  ver=$(api POST appStoreVersions -d "$(jq -nc --arg p "$plat" --arg v "$mkt" --arg a "$app" \
    '{data:{type:"appStoreVersions",attributes:{platform:$p,versionString:$v},relationships:{app:{data:{type:"apps",id:$a}}}}}')" | jq -er .data.id)
fi
api PATCH "appStoreVersions/$ver/relationships/build" -d "$(jq -nc --arg b "$build" '{data:{type:"builds",id:$b}}')" >/dev/null

sub=$(get reviewSubmissions --data-urlencode "filter[app]=$app" --data-urlencode "filter[platform]=$plat" \
  --data-urlencode "filter[state]=READY_FOR_REVIEW" | jq -r '.data[0].id // empty')
if [[ -z $sub ]]; then
  sub=$(api POST reviewSubmissions -d "$(jq -nc --arg p "$plat" --arg a "$app" \
    '{data:{type:"reviewSubmissions",attributes:{platform:$p},relationships:{app:{data:{type:"apps",id:$a}}}}}')" | jq -er .data.id)
fi
api POST reviewSubmissionItems -d "$(jq -nc --arg s "$sub" --arg v "$ver" \
  '{data:{type:"reviewSubmissionItems",relationships:{reviewSubmission:{data:{type:"reviewSubmissions",id:$s}},appStoreVersion:{data:{type:"appStoreVersions",id:$v}}}}}')" >/dev/null
api PATCH "reviewSubmissions/$sub" -d "$(jq -nc --arg s "$sub" '{data:{type:"reviewSubmissions",id:$s,attributes:{submitted:true}}}')" >/dev/null
echo "$plat $mkt ($build_no) submitted for review"
