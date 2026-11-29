#!/usr/bin/env bash
# Fails when any given APK/AAB/JAR/.app contains private key material (Apple .p8 / any PEM private key).
# Usage: scripts/check-no-apple-key.sh <artifact>...     Self-test: scripts/check-no-apple-key.sh --self-test
set -euo pipefail

# stripped PKCS#8 EC P-256 key (Apple .p8 body) or any PEM private key header
pattern='MIGHAgEAMBMGByqGSM49|PRIVATE KEY-----'

if [ "${1:-}" = "--self-test" ]; then
  t=$(mktemp -d); trap 'rm -rf "$t"' EXIT
  mkdir -p "$t/bad" "$t/good"
  echo 'x="MIGHAgEAMBMGByqGSM49AgEGCCqGSM49AwEHBG0w"' > "$t/bad/BuildKonfig.class"
  echo 'nothing here' > "$t/good/BuildKonfig.class"
  (cd "$t/bad" && zip -qr ../inner.jar .) && (cd "$t" && zip -q bad.apk inner.jar)
  (cd "$t/good" && zip -qr ../good.apk .)
  "$0" "$t/good.apk" >/dev/null || { echo "self-test FAILED: clean artifact rejected" >&2; exit 1; }
  if "$0" "$t/bad.apk" >/dev/null 2>&1; then echo "self-test FAILED: nested key not found" >&2; exit 1; fi
  echo "self-test ok"; exit 0
fi

[ $# -gt 0 ] || { echo "usage: $0 <apk|aab|jar|app>... | --self-test" >&2; exit 2; }
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
found=0

for target in "$@"; do
  dir="$work/$(basename "$target").x"
  mkdir -p "$dir"
  if [ -d "$target" ]; then cp -R "$target" "$dir/"; else unzip -qq -o "$target" -d "$dir"; fi
  # unpack nested jars (desktop bundles ship the app as jars inside .app); an unreadable jar fails the check
  while IFS= read -r -d '' jar; do
    mkdir -p "$jar.x"
    unzip -qq -o "$jar" -d "$jar.x" || { echo "FAIL: cannot unpack $jar" >&2; found=1; }
  done < <(find "$dir" -name '*.jar' -print0)
  hits=$(grep -rlaE "$pattern" "$dir" || true)
  if [ -n "$hits" ]; then
    echo "FAIL: private key material in $target:" >&2
    echo "${hits//$dir\//}" >&2
    found=1
  else
    echo "ok: $target"
  fi
done
exit $found
