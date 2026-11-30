#!/usr/bin/env bash
# Self-test for beta-version.sh: builds throwaway repos and checks its output.
set -euo pipefail
script=$(cd "$(dirname "$0")" && pwd)/beta-version.sh
fail=0
repo() { cd "$(mktemp -d)"; git init -q; git config user.email t@t; git config user.name t; }
commit() { for _ in $(seq "$1"); do git commit -q --allow-empty -m c; done; }
check() { # check <name> <expected> <bump> [released tags]
  local out; out=$(RELEASED_TAGS="${4:-}" "$script" "$3" | tr '\n' ' ')
  [[ $out == "$2 " ]] && echo "ok   $1" || { echo "FAIL $1: got '$out' want '$2'"; fail=1; }
}

repo; commit 1; git tag 3.12; commit 3
check "auto, nothing released"   "line= build=3.12.3 reused=false" auto
check "hotfix stays on line"     "line= build=3.12.3 reused=false" hotfix 3.12.1
check "auto after release"       "line=3.13 build=3.13.0 reused=false" auto 3.12.1
check "release on other line ignored" "line= build=3.12.3 reused=false" auto 3.11.9
check "minor"                    "line=3.13 build=3.13.0 reused=false" minor
check "major"                    "line=4.0 build=4.0.0 reused=false" major
git tag 3.12.2 HEAD~1
check "build tag is not an anchor" "line= build=3.12.3 reused=false" auto
git tag 3.12.3
check "existing build tag reused" "line= build=3.12.3 reused=true" minor
exit $fail
