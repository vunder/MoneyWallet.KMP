# 04 — Introduce an app-owned DeepLinkParser

**What to build:** A pure commonMain `DeepLinkParser` that maps a URI string to a `List<route>` (a synthetic back stack, e.g. `[MainRoutes.Main, AccountDetails(id)]`), or `null` if the URI is unknown. Wire it into the existing `ExternalUriHandler.listener` in `MainNavigation`. On Nav2, apply the result with `navController.navigate(route)` instead of `navigate(NavUri(uri))`. After this the `navDeepLink { … }` declarations no longer drive behaviour and can be removed. They are deleted in this issue, or at the latest in 09.

TDD: write the table-driven test first, one row per URI pattern currently declared through `navDeepLink`:
`mwapp://main/{tab}`, account details `{accountId}`, transactions `{reviewType}`, `transaction-edit` (`DEEP_LINK_ROUTE`) and the legacy `DEEP_LINK_ROUTE_OLD`, report `{reportType}?configName={configName}`, `transactions_preferences?scrollTo={scrollTo}`, `backup-sign-in-error` and `quota-error`. Also test unknown and malformed URIs.

**Blocked by:** 01, 02, 03 (the deep link targets must be typed routes).

**Status:** needs-triage

- [ ] `DeepLinkParserTest` in `composeApp/src/commonTest` covers every pattern above, plus unknown and malformed input
- [ ] `MainNavigation` handles external URIs only through the parser
- [ ] Notification, shortcut and widget entry points that build these URIs still open the right screen (manual check on Android, iOS, desktop)
- [ ] The `mwapp://main/{tab}` initial-tab behaviour (now read from `backStackEntry.arguments` with the `"foo"` savedState guard) is preserved, ideally by making `tab` a property of `MainRoutes.Main`
