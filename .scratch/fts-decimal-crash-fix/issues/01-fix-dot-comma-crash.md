# 01 — Fix FTS crash on dot/comma in search queries

**What to build:** Searching with a `.` or `,` in the query — e.g. a decimal amount like `12.50`, or text like `example.com` — no longer crashes the app. `buildFtsQuery` auto-wraps any unquoted word containing these characters into an FTS5 phrase literal instead of leaving it as an invalid multi-token bareword with a trailing prefix wildcard. Existing behavior for other special characters (`:`, `(`, `)`, etc.) and for explicit double-quoted phrases is unchanged.

**Blocked by:** None — can start immediately.

**Status:** ready-for-agent

- [x] Any unquoted word containing `.` or `,` is phrase-wrapped with a prefix wildcard on the last token: `12.50` → `"12 50"*`
- [x] Works with comma as the separator too: `12,50` → `"12 50"*`
- [x] Works for non-numeric words containing a dot: `example.com` → `"example com"*`
- [x] Mixes correctly with plain unquoted words: `12.50 groceries` → `"12 50"* groceries*`
- [x] Multiple separators in one word phrase-wrap all resulting sub-tokens in order: `1.234,56` → `"1 234 56"*`
- [x] A word where sanitizing yields only one sub-token is emitted as a plain prefix term, not phrase-wrapped: `foo.` → `foo*`
- [x] No regression: words with other special characters and no `.`/`,` keep the existing independent-AND behavior: `foo:bar` → `foo* bar*`
- [x] No regression: explicit double-quoted phrases are unaffected: `"foo:bar"` → `"foo bar"`
- [x] Cyrillic cases work: `сайт.ру` → `"сайт ру"*`; `1500.50 продукты` → `"1500 50"* продукты*`
- [x] Unit tests added to `FtsQueryBuilderUnitTest.kt` covering all cases above
