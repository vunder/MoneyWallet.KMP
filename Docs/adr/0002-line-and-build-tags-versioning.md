# ADR-0002: Line tags and Build tags for versioning

## Status
Superseded: CI no longer creates tags. Version = `git describe` (nearest `MAJOR.MINOR` tag + commits since); Release tags are created by hand.

## Context
Versions come from `git describe`: nearest `MAJOR.MINOR` tag + commits since it (e.g. `1.2-54`). One tag was doing two jobs — anchoring the commit count and marking what shipped. Tagging a shipped commit therefore reset the count and forced a new minor, so an urgent fix to a released build could not stay on its line (`1.2.54` → `1.2.57`).

## Decision
Two tag kinds (see GLOSSARY.md):
- **Line tag** `MAJOR.MINOR` — start of a version line; the only anchor for the Build number. Never moves.
- **Build tag** `MAJOR.MINOR.BUILD` — created by CI for every published Beta; never used as a version anchor (`git describe` excludes three-part tags).

A Release (promotion of a Beta) marks its Build as released; the next "Publish beta" with `bump: auto` then places the next Line tag (`minor+1`). An urgent fix uses `bump: hotfix` to stay on the released line. Version code stays the total commit count.

## Considered Options
- **Delete the release tag to hotfix** — rejected: loses the record of what is in production and deleted tags resurface from local clones.
- **Hotfix branches** (`release/1.2`) — deferred: everything ships from `master`; adds branch-aware version math.
- **Version code from tag** (`major*10000+…`) — rejected: could fall below codes already in the stores.
