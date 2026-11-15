# 02 — Convert transactions list string routes to type-safe routes

**What to build:** Replace the 11 string-route destinations in `transactions/presentation/TransactionsNavigation.kt` with `@Serializable` route classes (still on Nav2). `reviewType` becomes a constructor property. Update all `navigate(...)` callers, including any from `MainScreen`, the dashboard and reports. The `mwapp://…/{reviewType}` deep link must keep working.

**Blocked by:** None — can start immediately (independent of 01).

**Status:** needs-triage

- [x] No string-route destinations remain in `TransactionsNavigation.kt`
- [x] `getBackStackEntry(...)` calls use the typed route class
- [x] `TransactionsScreen.*.route` string usages are gone project-wide
- [ ] The transactions deep link still opens the list with the right review type
- [x] `TransactionsListScreenUITest`, `TransactionsListContentUITest` and `TransactionsListViewModelUnitTest` stay green

## Comments

**Implementation (branch `feature/nav-3-phase-1-typed-routes`):**
- `TransactionsScreen` (string routes) has been replaced by the `@Serializable sealed interface TransactionsRoutes` in `transactions/domain/TransactionsRoutes.kt`. The unused `Duplicate`/`Schedule` routes (their dialogs were commented out) were dropped.
- As in 01, every route has an `@SerialName` equal to its former string route, so the Nav2 patterns (`transactions-list/{reviewType}`) and the analytics screen names are unchanged.
- `List.reviewType` stays a `String`, because `TransactionsListViewModel` reads `"reviewType"` from `SavedStateHandle` as `String?`. An enum property would be stored as an enum and break that read. A `type: ReviewType` getter and a `List(ReviewType)` constructor keep call sites typed.
- The deep link pattern and URI builder live on the route (`TransactionsRoutes.List.DEEP_LINK` / `deepLinkUri(type)`). The Glance widget `ViewAllTransactionsAction` now uses `deepLinkUri(ReviewType.Total)`, which produces the same URI as before.
- Callers updated: `MainScreen` (dashboard → transactions) and `ViewAllTransactionsAction` (android widget).
- Tests: `TransactionsRoutesTest` (new, 3 tests). The full `:composeApp:desktopTest` passes (1284 tests), and `./gradlew test` (Android host tests and Android compile) passes.

**Testing note for the rest of the migration:** `./gradlew test` only runs the Android host tests. The `commonTest` suites (including all new route tests) run under `:composeApp:desktopTest`, so run both before marking an issue done.
