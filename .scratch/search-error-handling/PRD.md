Status: ready-for-agent

# Prevent Crash on Search Query Errors

## Problem Statement

When a search query triggers a database error (e.g. an invalid SQL/FTS expression), the app crashes instead of failing gracefully. This can happen across several search surfaces: searching accounts, categories, projects, receivers, tags, and transactions (via the transaction totals/counts shown alongside the transactions list). The user gets no explanation — the app simply crashes — and no diagnostic information reaches the development team.

## Solution

Search queries that fail no longer crash the app. Instead, the affected search surface shows an empty result set, the user sees a generic snackbar message indicating the search failed, and the underlying exception is logged via `CrashLogger.logError` with a source label identifying exactly where the failure occurred. This is implemented as a single reusable mechanism applied consistently across every search surface, so all search failures behave the same way.

## User Stories

1. As a user, I want a failed search to show an empty result list instead of crashing the app, so that I can continue using the app.
2. As a user, I want to see a clear, generic message when a search fails, so that I understand something went wrong (without being shown a confusing technical error).
3. As a user typing a search query that keeps failing while I type, I want the error message to appear only once (not repeatedly on every keystroke), so that I'm not spammed with the same notification.
4. As a user, once my search query becomes valid again (or I clear it), I want the app to recover automatically and show results again, so that I don't have to restart the app or the screen.
5. As a user searching accounts, I want this crash protection to apply the same way it does for categories, projects, receivers, tags, and transactions, so that my experience is consistent no matter what I'm searching.
6. As a developer, I want every search failure logged via `CrashLogger.logError` with a source string identifying which search surface failed, so that I can triage and fix the underlying cause.
7. As a developer, I want this error-handling behavior implemented once and reused everywhere it's needed, so that fixing or improving the behavior doesn't require touching six different call sites.
8. As a user browsing the transactions list, I want this fix to also protect the transaction totals/counts shown alongside the list (which are computed by a separate query from the same search filter), since a failure there is just as disruptive as a failure in the list itself.

## Implementation Decisions

- **Root cause:** several DAO search methods (`AccountDao.query`, `ProjectDao.query`, `CategoryDao.getAll`, and the equivalent methods on `ReceiverDao`/`TagDao`) return a plain `Flow` produced by a Room `@RawQuery`. If the underlying SQL/FTS query throws, the exception propagates directly through the `Flow` — if the collecting coroutine has no handler for it, this is an uncaught exception that crashes the app. The Transactions list itself is `PagingSource`-based, which Room already protects (a failing query becomes `LoadResult.Error`, not a crash) — but the transaction totals/counts shown alongside the list (`getReviewSum`, `getReviewCount`, `getSumForAccount`, `getCountForAccount`) are separate `Flow`-based queries built from the same search filters, and are just as crash-prone as the catalog searches.
- **Scope:** covers every `Flow`-based query whose SQL is built from search/filter input — the catalog `query`/`getAll` DAO methods (Account, Category, Project, Receiver, Tag) and the transaction sum/count flows. The Paging-based transaction list itself is out of scope (see Out of Scope).
- **Fix location: ViewModel layer.** Error handling is applied where each of these Flows is consumed (in the relevant ViewModel), not inside the DAO methods themselves. If a specific call site turns out to require DAO-level handling instead, that is a separate decision to be made when encountered — not assumed upfront.
- **Single shared mechanism.** One reusable function wraps a `Flow<T>`, given a `CrashLogger` instance, a `source` label, and an empty fallback value. Every call site (~6) applies this same function to its search-derived Flow rather than writing its own `catch` block. This guarantees identical behavior everywhere and keeps the "once per error episode" logic in one place.
- **On error:**
  - Logs via `CrashLogger.logError(throwable, source)`, where `source` is a descriptive, per-call-site string (e.g. `"AccountDao.query"`, `"TransactionsListViewModel.reviewSum"`), matching the existing convention used elsewhere in the codebase (e.g. `"LicenseServiceImpl.getIapClient.isEnvReady"`).
  - Posts a `ShowSnackbarMessageEvent` via `GlobalBus.post(...)` with a **generic, fixed message** — the same message text regardless of the underlying exception. The raw exception message is never shown to the user; it only goes to `CrashLogger.logError`.
  - Emits an **empty list** (or equivalent empty value for non-list Flows) as the fallback, not the unfiltered "all" list — an empty result is a more honest signal that the specific search failed, whereas silently substituting the full unfiltered list could look like a confusing, unexplained behavior change.
- **Snackbar shown once per error episode, not once per emission.** Because search-as-you-type re-runs the query on every keystroke, a search that keeps failing while the user is still typing must not re-fire the snackbar on every failed emission. The mechanism tracks whether the immediately preceding emission was already an error and only triggers the snackbar on the transition into an error state. A subsequent successful emission resets this, so a later failure fires the snackbar again.
- **No DAO-level try/catch assumed.** The default is ViewModel-level handling via the shared mechanism. DAO-level handling is only introduced if a specific call site is later found to require it.

## Testing Decisions

- **Unit-test the shared mechanism directly**, not each of the six consuming ViewModels. This is a pure/self-contained function (Flow in, Flow out, given a `CrashLogger` and `source`), and is the single highest-value seam to test — testing it once, thoroughly, covers all six call sites by construction.
- Good tests here verify **external, observable behavior**: given a Flow that throws (once, or repeatedly across multiple emissions), does the mechanism emit the correct empty fallback, call `logError` with the correct `source` exactly once per failure, and post exactly one `ShowSnackbarMessageEvent` across a run of consecutive failures (not one per failure)? A subsequent successful emission after a run of failures should allow a following failure to trigger the snackbar again.
- **No redundant per-ViewModel wiring tests.** Verifying that each ViewModel merely applies the shared mechanism to its search Flow would be duplicating the same assertions six times over; that is not required.
- **Prior art:** existing Flow/coroutine-based unit tests in the `composeApp/src/commonTest/kotlin/ru/alexeystarchikov/moneywallet/viewModels/` and `.../application/` directories (e.g. `AccountDetailsViewModelUnitTest.kt`) for patterns around testing Flow-based ViewModel behavior with `kotlinx-coroutines-test`.

## Out of Scope

- The Transactions list itself (the `PagingSource`-based path) — Room already prevents a crash there via `LoadResult.Error`. Wiring a snackbar/`logError` for `LoadState.Error` in the transactions list UI is a separate, follow-up concern, not part of this fix.
- Localizing or customizing the snackbar message per search surface — the message is generic and identical everywhere.
- Surfacing the raw exception message or any technical detail to the user.
- Changing the search/filter query-building logic itself (e.g. `buildFtsQuery`) — this fix is purely about not crashing when a query fails, regardless of why it failed.
- DAO-level error handling — only introduced later, per call site, if specifically needed.

## Further Notes

- This work is defense-in-depth, distinct from the earlier `buildFtsQuery` fixes (`.scratch/fts-quoted-phrases/`, `.scratch/fts-decimal-crash-fix/`) that made the FTS query string itself always syntactically valid. Those fixes reduce how often a query error can occur; this fix ensures that if one occurs anyway (from FTS or any other cause), the app degrades gracefully instead of crashing.
- `ShowSnackbarMessageEvent` is posted via `GlobalBus.post(...)` and displayed by a single global subscriber in `App.kt` using `SnackbarHostState`; this is the established, existing mechanism for surfacing this kind of message and requires no new plumbing.
