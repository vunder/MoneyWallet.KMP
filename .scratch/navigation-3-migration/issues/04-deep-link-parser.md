# 04 — Introduce an app-owned DeepLinkParser

**What to build:** A pure commonMain `DeepLinkParser` that maps a URI string to a `List<route>` (a synthetic back stack, e.g. `[MainRoutes.Main, AccountDetails(id)]`), or `null` if the URI is unknown. Wire it into the existing `ExternalUriHandler.listener` in `MainNavigation`. On Nav2, apply the result with `navController.navigate(route)` instead of `navigate(NavUri(uri))`. After this the `navDeepLink { … }` declarations no longer drive behaviour and can be removed. They are deleted in this issue, or at the latest in 09.

TDD: write the table-driven test first, one row per URI pattern currently declared through `navDeepLink`:
`mwapp://main/{tab}`, account details `{accountId}`, transactions `{reviewType}`, `transaction-edit` (`DEEP_LINK_ROUTE`) and the legacy `DEEP_LINK_ROUTE_OLD`, report `{reportType}?configName={configName}`, `transactions_preferences?scrollTo={scrollTo}`, `backup-sign-in-error` and `quota-error`. Also test unknown and malformed URIs.

**Blocked by:** 01, 02, 03 (the deep link targets must be typed routes).

**Status:** needs-triage

- [x] `DeepLinkParserTest` in `composeApp/src/commonTest` covers every pattern above, plus unknown and malformed input
- [x] `MainNavigation` handles external URIs only through the parser
- [ ] Notification, shortcut and widget entry points that build these URIs still open the right screen (manual check on Android, iOS, desktop)
- [x] The `mwapp://main/{tab}` initial-tab behaviour (now read from `backStackEntry.arguments` with the `"foo"` savedState guard) is preserved, ideally by making `tab` a property of `MainRoutes.Main`

## Comments

**Implementation (branch `feature/nav-3-phase-2-seams`):**
- `navigation/DeepLinkParser.kt` (commonMain) is a small self-contained matcher. It does not use platform URI classes, and it percent-decodes with the existing `urlencoder` library. It returns the **target route** (`Any?`), not a list. Building the synthetic back stack (e.g. `[MainRoutes.Main(), target]`) is left to issue 09, because on Nav2 the target is simply pushed on top of the current stack, which is the current behaviour.
- Covered patterns: `main/{tab}`, `account-details/{id}`, `transactions-list/{reviewType}`, `transaction-edit` (current and legacy query arguments), `report-details/{reportType}?configName=`, `prefs/transactions_preferences`, `prefs/database_preferences`, `prefs/sync_preferences`, `backup-sign-in-error`, `quota-error`. The issue list missed the database/sync preference links; they are included.
- Matches Nav2 semantics: `transaction-edit` maps the query arguments of `DEEP_LINK_ROUTE_OLD` by name, and `date`/`atDate` are ignored as before (`atDate` was never a route field). Invalid boolean flags keep their defaults.
- Stricter than before, by design: unknown URIs (e.g. the iOS Yandex OAuth redirect `mwapp://oauth.yandex.ru/`), unknown review types and malformed percent-encoding return `null` and are logged. Previously `navigate(NavUri(uri))` threw for any URI without a matching destination.
- `MainRoutes.Main` is now `data class Main(val tab: String? = null)`. The main screen reads the initial tab via `toRoute<MainRoutes.Main>().tab`, keeping the existing `"foo"` guard. Every existing use was `MainRoutes.Main::class`, so no other call sites changed.
- **The `navDeepLink` declarations are kept for now (removal deferred to 09).** On Android no code calls `ExternalUriHandler.onNewUri`: deep links work only because Nav2's `NavHost` handles the activity intent automatically. For `FLAG_ACTIVITY_NEW_TASK` intents (widgets, notifications) it even restarts the task with a synthetic back stack. Removing the declarations now would require new Android intent handling with different task/back-stack behaviour. That belongs with the Nav3 swap, where Nav2's automatic handling goes away anyway. Until then, the parser handles iOS/desktop (`ExternalUriHandler`) and Nav2 handles Android intents. Both use the same patterns (the `DEEP_LINK` constants on the routes).
- **Pre-existing behaviour to revisit in 09** (not changed here): a deep link opened while the PIN screen is showing is pushed on top of it, so the target is shown before the PIN is entered. This happens via `ExternalUriHandler` on iOS/desktop and via Nav2's synthetic stack on Android.
- Tests: `DeepLinkParserTest` (new, 18 tests). The full `:composeApp:desktopTest` passes (1306 tests).
