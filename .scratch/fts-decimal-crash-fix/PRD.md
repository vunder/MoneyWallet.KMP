Status: ready-for-agent

# Fix FTS Crash on Dot/Comma in Search Queries

## Problem Statement

The app crashes when a user types a search query containing a period (`.`) or comma (`,`) — for example, searching for a transaction by its decimal amount (`12.50`) or by any text containing these characters (`example.com`). This makes a common and useful search pattern (searching transactions by amount) completely unusable.

## Solution

Search queries containing `.` or `,` no longer crash the app. Any unquoted search word containing these characters is treated as an exact adjacency phrase internally, so the underlying FTS5 query stays valid regardless of how the word's punctuation is tokenized. Text and amount search continue to work side by side, since amount search is a separate mechanism from full-text search and is unaffected by this fix.

## User Stories

1. As a user, I want to search for a transaction by its decimal amount (e.g. `12.50`) so that I can find it without the app crashing.
2. As a user, I want to search for text containing a comma or period (e.g. `example.com`, `5,000`) so that the app doesn't crash regardless of what I type.
3. As a user, I want my existing search behavior for other punctuation (colons, parentheses, etc.) to keep working exactly as it does today.
4. As a user, I want quoted exact-phrase search (from the earlier quoted-phrase feature) to continue working unchanged.
5. As a user, I want this fix to work for both Latin and Cyrillic search text, since I may search in either alphabet.
6. As a user typing a partial decimal (e.g. `12.5`), I want incremental/prefix search to still work on the last part of what I typed.

## Implementation Decisions

- **Change is isolated to `buildFtsQuery`** — the same pure function in the `helpers` package touched by the earlier quoted-phrase work (tickets 01/02 in `.scratch/fts-quoted-phrases/`). No callers change.
- **Root cause:** the `unicode61` tokenizer used by all FTS5 virtual tables treats `.` and `,` as token separators (punctuation category). Previously, `buildFtsQuery` passed these characters through unchanged, so a word like `12.50` became the FTS5 term `12.50*`. At match time this bareword resolves to two tokens (`12`, `50`), and FTS5's `*` prefix operator only accepts a bareword resolving to exactly one token — applying it to a multi-token bareword is a query syntax error, which surfaces as an uncaught exception (crash).
- **Fix approach: auto-wrap as an FTS5 phrase.** Any unquoted word containing `.` or `,` is treated specially: its sanitized sub-tokens (split on the same rules as before, including `.`/`,` as split points) are joined into a single FTS5 phrase literal with the prefix operator applied only to the phrase's last token (e.g. `12.50` → `"12 50"*`). Phrases are permitted to span multiple tokens in FTS5, so this is always valid syntax — the crash is structurally eliminated. This is preferred over an alternative (reconfiguring the `unicode61` tokenizer's `separators`/`tokenchars` to keep `.`/`,` as part of tokens) because that alternative requires a schema migration and re-indexing of all five FTS tables and changes matching behavior for all existing indexed fields, not just numbers.
- **No escaping mechanism exists in FTS5** (no backslash-style character escaping) — phrase-wrapping is the correct mechanism to make characters that would otherwise be split by the tokenizer safe to search for.
- **Universal scope, not numeric-only.** The phrase-wrap applies to any unquoted word containing `.` or `,`, regardless of whether the word looks like a number. This is simpler (no digit-detection heuristic) and fixes the crash for every input that could trigger it, not just decimal-looking ones.
- **Single-token optimization.** If sanitizing a word yields only one non-empty sub-token (e.g. a trailing period with nothing after it), the word is emitted as a plain prefix term (`token*`), not an unnecessary single-token phrase — minimizing behavior change from the current implementation.
- **No change to existing special-character handling.** Words containing other FTS-special characters (`:`, `(`, `)`, `+`, `-`, `{`, `}`, `^`, `*`) but no `.`/`,` continue to be split into independent AND-ed prefix terms, exactly as fixed in ticket 01 of the quoted-phrase feature. This fix only changes behavior for words that contain `.` or `,`.
- **Quoted-phrase behavior (ticket 02) is unaffected.** Explicit double-quoted phrases already collapse internal punctuation to spaces and remain exact phrases with no prefix wildcard; this fix only changes how *unquoted* words containing `.`/`,` are handled.
- **Amount search is unaffected.** `TransactionsListViewModel.paramsToFilters` parses the raw search pattern via `toDoubleOrNull()` into a separate `AmountFilter`, entirely independent of `buildFtsQuery` and the FTS index (transaction amounts are not part of the FTS-indexed text). This fix does not touch that code path.
- **No defensive error handling added.** No safety net is introduced around raw FTS query execution (e.g. catching a SQLite exception and falling back to an unfiltered list). This fix is scoped narrowly to making `buildFtsQuery` produce always-valid FTS5 syntax; broader exception-handling around DB queries is a separate concern if it comes up again.

## Testing Decisions

- **Test `buildFtsQuery` directly** — it is a pure function (string in, string out) with no dependencies, the same seam used for tickets 01/02. This is the highest and only seam needed.
- Tests verify the **output string** for a given input, matching the existing test style in `FtsQueryBuilderUnitTest.kt`.
- **Test file:** `composeApp/src/commonTest/kotlin/ru/alexeystarchikov/moneywallet/helpers/FtsQueryBuilderUnitTest.kt` (existing file, extended).
- **Key test cases (English):**
  - Decimal number: `12.50` → `"12 50"*`
  - Comma-separated number: `12,50` → `"12 50"*`
  - Non-numeric text with a dot: `example.com` → `"example com"*`
  - Mixed with a plain word: `12.50 groceries` → `"12 50"* groceries*`
  - Trailing period, single resulting token: `foo.` → `foo*` (not phrase-wrapped)
  - Multiple separators: `1.234,56` → `"1 234 56"*`
  - Regression check: `foo:bar` still → `foo* bar*` (unchanged, no dot/comma present)
  - Regression check: a quoted phrase like `"foo:bar"` still → `"foo bar"` (unchanged from ticket 02)
- **Key test cases (Cyrillic):**
  - Decimal-like Cyrillic-adjacent number: `1500.50` mixed with Cyrillic word, e.g. `1500.50 продукты` → `"1500 50"* продукты*`
  - Cyrillic text with a dot: `сайт.ру` → `"сайт ру"*`

## Out of Scope

- Changing tokenizer configuration (`separators`/`tokenchars`) or any FTS5 schema/migration changes.
- Adding locale-aware decimal separator support to amount search (e.g. accepting `,` as a decimal separator in `toDoubleOrNull()`-based amount parsing). Amount search behavior is unchanged by this fix.
- Adding defensive error handling / crash safety nets around FTS query execution.
- Changing behavior for other FTS-special characters (`:`, `(`, `)`, etc.) when no `.`/`,` is present.
- UI changes.

## Further Notes

- This fix builds directly on the quoted-phrase mechanism introduced in `.scratch/fts-quoted-phrases/issues/02-add-quoted-phrase-support.md` — the same phrase-literal construction is reused internally for the new dot/comma case, just triggered automatically rather than by explicit user-typed quotes.
- The `unicode61 remove_diacritics 2` tokenizer (used across all FTS tables, see `database/.../dao/migrations/Fts.kt`) is the reason `.`/`,` cause this crash: it treats punctuation as separators, so any bareword containing them will always resolve to multiple tokens regardless of context.
