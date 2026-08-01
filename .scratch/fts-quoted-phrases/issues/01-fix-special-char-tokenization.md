# 01 — Fix FTS special character tokenization

**What to build:** When a user types search text containing punctuation like colons, parentheses, or
other FTS-special characters (`*^()+\-:{}`), the query builder should replace those characters with
spaces rather than stripping them. This aligns query tokenization with the `unicode61` tokenizer
used by the FTS index — punctuation is a token separator at index time, so it must be a separator at
query time too. For example, searching `foo:bar` should find records indexed with "foo bar" by
producing `foo* bar*`, not `foobar*` (which matches nothing).

**Blocked by:** None — can start immediately.

**Status:** ready-for-agent

- [x] `buildFtsQuery` replaces FTS-special characters with spaces instead of stripping them
- [x] Single quotes are stripped without space replacement (exception to the rule above)
- [x] Double quotes are stripped (they will become meaningful in ticket 02)
- [x] Unit tests added covering: basic unquoted tokens, special character replacement, single quote
  stripping, blank/empty input returning null, Cyrillic unquoted tokens
