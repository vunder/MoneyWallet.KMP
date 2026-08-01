# 02 — Add quoted phrase support to FTS search

**What to build:** Users can wrap search terms in double quotes for exact phrase matching.
`"My Project" expense` finds records containing the exact phrase "My Project" AND any word starting
with "expense". Quoted phrases have no prefix wildcard — the point is exact-name lookup. Unquoted
tokens continue to use prefix matching. The two modes combine with AND logic.

Edge cases: unmatched quotes are stripped and words fall back to prefix tokens. Single quotes inside
phrases are stripped without space. FTS-special characters inside phrases are replaced with spaces.

**Blocked by:** 01 — Fix FTS special character tokenization

**Status:** ready-for-agent

- [x] `buildFtsQuery` parses double-quoted segments as FTS5 phrase literals (no `*` suffix)
- [x] Mixed queries work: `"My Project" foo` → `"My Project" foo*`
- [x] Multiple quoted phrases work: `"Project A" "Category B"` → `"Project A" "Category B"`
- [x] Unmatched quotes are stripped, words become prefix tokens: `"unclosed quote` →
  `unclosed* quote*`
- [x] Single quotes inside phrases are stripped: `"O'Brien"` → `"OBrien"`
- [x] FTS-special characters inside phrases are replaced with spaces: `"foo:bar"` → `"foo bar"`
- [x] Empty quoted phrases are ignored: `"" foo` → `foo*`
- [x] Cyrillic phrases work: `"Мой проект" расход` → `"Мой проект" расход*`
- [x] Unit tests cover all cases above
