#!/usr/bin/env bash
# Prints a 20-minute App Store Connect API JWT (ES256). Env: ASC_KEY_ID, ASC_ISSUER_ID, ASC_KEY_PATH (.p8).
set -euo pipefail
: "${ASC_KEY_ID:?}" "${ASC_ISSUER_ID:?}" "${ASC_KEY_PATH:?}"
b64u() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }
now=$(date +%s)
h=$(printf '{"alg":"ES256","kid":"%s","typ":"JWT"}' "$ASC_KEY_ID" | b64u)
p=$(printf '{"iss":"%s","iat":%d,"exp":%d,"aud":"appstoreconnect-v1"}' "$ASC_ISSUER_ID" "$now" $((now + 1200)) | b64u)
# openssl emits a DER signature; JWT wants raw r||s, each left-padded to 32 bytes
rs=$(printf '%s.%s' "$h" "$p" | openssl dgst -sha256 -sign "$ASC_KEY_PATH" | openssl asn1parse -inform DER |
  awk -F: '/INTEGER/{print $NF}' | while read -r x; do x=$(printf '%64s' "$x" | tr ' ' 0); printf '%s' "${x: -64}"; done)
printf '%s.%s.%s\n' "$h" "$p" "$(printf '%s' "$rs" | xxd -r -p | b64u)"
