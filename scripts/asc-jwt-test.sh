#!/usr/bin/env bash
# Self-test for asc-jwt.sh: signs with a throwaway P-256 key and verifies the ES256 signature.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
t=$(mktemp -d); trap 'rm -rf "$t"' EXIT
openssl genpkey -algorithm EC -pkeyopt ec_paramgen_curve:P-256 -out "$t/k.p8" 2>/dev/null
openssl pkey -in "$t/k.p8" -pubout -out "$t/pub.pem"
b64d() { local s=$(tr -- '-_' '+/' <<<"$1"); while (( ${#s} % 4 )); do s+==; done; openssl base64 -d -A <<<"$s"; }
for _ in 1 2 3 4 5 6 7 8; do # r/s with leading zeros appear in some runs
  jwt=$(ASC_KEY_ID=KID ASC_ISSUER_ID=ISS ASC_KEY_PATH="$t/k.p8" "$here/asc-jwt.sh")
  IFS=. read -r h p s <<<"$jwt"
  [ "$(b64d "$h" | jq -r .kid)" = KID ]
  [ "$(b64d "$p" | jq -r .aud)" = appstoreconnect-v1 ]
  [ "$(b64d "$p" | jq -r .iss)" = ISS ]
  b64d "$s" > "$t/raw"; [ "$(wc -c < "$t/raw")" -eq 64 ]
  r=$(xxd -p -l 32 "$t/raw" | tr -d '\n'); sv=$(xxd -p -s 32 "$t/raw" | tr -d '\n')
  printf 'asn1=SEQUENCE:sig\n[sig]\nr=INTEGER:0x%s\ns=INTEGER:0x%s\n' "$r" "$sv" > "$t/sig.cnf"
  openssl asn1parse -genconf "$t/sig.cnf" -out "$t/sig.der" >/dev/null
  printf '%s.%s' "$h" "$p" | openssl dgst -sha256 -verify "$t/pub.pem" -signature "$t/sig.der" >/dev/null
done
echo OK
