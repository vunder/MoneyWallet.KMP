Status: ready-for-agent

# FTS Quoted Phrase Search

## Problem Statement

When a user searches for an entity by its exact name (e.g. a project called "My Project"), the FTS
search splits the query into individual words and prefix-matches each one independently. This
returns results for any entity containing words starting with "My" AND words starting with "
Project" — pulling in unrelated matches like "My Other Project" or "Project Alpha". There is no way
to search for an exact multi-word name.

## Solution

Add double-quote syntax to the search field. Text wrapped in double quotes is treated as an exact
phrase match in the FTS5 MATCH expression. Unquoted text continues to work as prefix-matched tokens.
The two can be mixed freely: `"My Project" expense` finds records matching the exact phrase "My
Project" AND any word starting with "expense".

## User Stories

1. As a user, I want to wrap a search term in double quotes so that I can find entities with an
   exact multi-word name.
2. As a user, I want to search for `"My Project"` so that I only see transactions tagged with that
   specific project, not "My Other Project".
3. As a user, I want to mix quoted and unquoted terms (e.g. `"My Project" food`) so that I can
   narrow results by exact entity name AND additional keywords.
4. As a user, I want unquoted words to continue working as prefix searches so that incremental
   search still works as I type.
5. As a user, I want to search for Cyrillic entity names in quotes (e.g. `"Мой проект"`) so that
   exact-name search works for my language.
6. As a user, I want malformed quotes (e.g. `"unclosed`) to be handled gracefully — falling back to
   prefix search rather than breaking.
7. As a user, I want the search to work the same way across all searchable entities (accounts,
   categories, projects, receivers, tags, transactions) since they all use the same query builder.
8. As a user, I want multiple quoted phrases in one query (e.g. `"Project A" "Category B"`) so that
   I can combine exact matches for different entities.
9. As a user, I want special characters inside quotes (like colons or parentheses) to not break the
   search.
10. As a user, I want the AND logic preserved — more terms typed means fewer results, not more.

## Implementation Decisions

- **Change is isolated to `buildFtsQuery`** — a single pure function in the `helpers` package that
  converts user input into an FTS5 MATCH expression. All 7 callers (TransactionsListViewModel,
  AccountDetailsViewModel, CategoriesViewModel, ProjectsViewModel, and others) pass user input
  through this function unchanged. The return type (`String?`) and caller contract remain the same.
- **Double quotes delimit exact phrases.** A quoted segment like `"My Project"` produces the FTS5
  phrase literal `"My Project"` (no prefix wildcard). Unquoted tokens continue to get a `*` suffix
  for prefix matching.
- **AND semantics between all terms.** FTS5 implicit AND (space-separated) is preserved. No change
  from current behavior.
- **No prefix matching inside quoted phrases.** The purpose of quoting is exact-name lookup.
  `"My Project"` matches "My Project" but not "My Projects".
- **Unmatched quotes are stripped.** If a closing `"` is missing, the orphan quote character is
  removed and all words become regular prefix tokens. This is a graceful degradation, not an error.
- **Single quotes inside phrases are stripped without replacement.** `"O'Brien"` becomes `"OBrien"`.
  This is a known mismatch with the `unicode61` tokenizer (which splits on `'`), accepted because
  Cyrillic entity names — the primary use case — do not contain apostrophes.
- **FTS-special characters inside phrases are replaced with spaces.** Characters `*^()+\-:{}` inside
  a quoted phrase become spaces, aligning with how the `unicode61` tokenizer treats punctuation as
  token separators. This ensures `"foo:bar"` matches indexed content tokenized as `foo bar`.
- **FTS-special characters in unquoted tokens are also replaced with spaces** (changed from the
  current behavior of stripping without space). This aligns unquoted tokenization with the FTS index
  and fixes a latent mismatch where `foo:bar` previously became `foobar*` (no match) instead of
  `foo* bar*` (matches).

## Testing Decisions

- **Test the `buildFtsQuery` function directly** — it is a pure function (string in, string out)
  with no dependencies. This is the highest possible seam: one function, no mocking.
- Tests should verify the **output string** for a given input, not internal parsing steps. Good
  tests assert the FTS5 MATCH expression that will be sent to SQLite.
- **Test file:**
  `composeApp/src/commonTest/kotlin/ru/alexeystarchikov/moneywallet/helpers/FtsQueryBuilderUnitTest.kt`
- **Prior art:** existing unit tests in `composeApp/src/commonTest/` (e.g.
  `BigDecimalExtensionsUnitTest.kt`, `TransactionUnitTest.kt`) — same package structure, same test
  framework.
- **Key test cases:**
    - Quoted phrase: `"my project"` → `"my project"`
    - Mixed: `"my project" foo` → `"my project" foo*`
    - Unquoted (unchanged): `foo bar` → `foo* bar*`
    - Unmatched quote: `"unclosed quote` → `unclosed* quote*`
    - Single quote stripping: `"O'Brien"` → `"OBrien"`
    - Special chars in phrase: `"foo:bar"` → `"foo bar"`
    - Special chars unquoted: `foo:bar` → `foo* bar*`
    - Cyrillic phrase: `"Мой проект"` → `"Мой проект"`
    - Cyrillic mixed: `"Мой проект" расход` → `"Мой проект" расход*`
    - Cyrillic unquoted: `Мой проект` → `Мой* проект*`
    - Blank / empty: `""`, `" "`, `` → `null`
    - Multiple phrases: `"Project A" "Category B"` → `"Project A" "Category B"`
    - Empty phrase: `"" foo` → `foo*`

## Out of Scope

- Changing boolean logic (OR support, NOT operators).
- UI changes (no quote-button, no syntax hints in the search field).
- Changes to FTS index schema, tokenizer configuration, or triggers.
- Prefix matching inside quoted phrases.
- Escaping or preserving single quotes to match tokenizer behavior.
- Search ranking or result ordering changes.

## Further Notes

- The `unicode61 remove_diacritics 2` tokenizer is used across all FTS tables. It is
  case-insensitive and handles Cyrillic natively. The phrase matching relies on this tokenizer
  producing the same token sequence at index time and query time.
- The FTS tables cover: AccountFts (Name), ReceiverFts (Name), TagFts (Name), CategoryFts (
  FullName), ProjectFts (FullName), TransactionFts (concatenated text fields). All go through
  `buildFtsQuery` via their respective DAO `query()` methods.
