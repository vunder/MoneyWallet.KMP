#!/usr/bin/env bash
# Usage: RELEASED_TAGS="<released Build tags, one per line>" beta-version.sh <auto|hotfix|minor|major>
# Prints: line=<Line tag to create, or empty> build=<Build tag> reused=<true if HEAD already has a Build tag>
# Rules: docs/adr/0002-line-and-build-tags-versioning.md. Creates nothing.
set -euo pipefail
bump=${1:-auto}
[[ $bump =~ ^(auto|hotfix|minor|major)$ ]] || { echo "bump must be auto|hotfix|minor|major" >&2; exit 1; }

existing=$(git tag --points-at HEAD | grep -E '^[0-9]+\.[0-9]+\.[0-9]+$' | sort -V | tail -1 || true)
if [[ -n $existing ]]; then printf 'line=\nbuild=%s\nreused=true\n' "$existing"; exit 0; fi

line=$(git describe --tags --abbrev=0 --exclude='*.*.*')
major=${line%.*}; minor=${line#*.}
if [[ $bump == auto ]] && grep -qE "^${line//./\\.}\.[0-9]+$" <<<"${RELEASED_TAGS:-}"; then bump=minor; fi
case $bump in
  minor) new="$major.$((minor + 1))" ;;
  major) new="$((major + 1)).0" ;;
  *) new= ;;
esac
if [[ -n $new ]]; then build="$new.0"
else build="$line.$(git rev-list --count "$line..HEAD")"; fi
printf 'line=%s\nbuild=%s\nreused=false\n' "$new" "$build"
