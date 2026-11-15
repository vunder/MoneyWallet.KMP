# 01 — Convert account details string routes to type-safe routes

**What to build:** Replace the 16 string-route `composable("…")`/`dialog("…")` destinations in `accounts/presentation/details/AccountDetailsNavigation.kt` with `@Serializable` route classes (still on Nav2). Arguments (`accountId`, the `IntType` args) become constructor properties, and the `navArgument`/`NavType` declarations go away. Update every `navigate("…/$id")` call site and the `popUpTo(AccountDetailsScreen.Details.route + "/{accou…")` calls to use the typed routes. The `{accountId}` deep link must keep working, using `navDeepLink<T>(basePath = …)`.

**Blocked by:** None — can start immediately.

**Status:** needs-triage

- [ ] No `composable(`/`dialog(` with a string route remains in `AccountDetailsNavigation.kt`
- [ ] `getBackStackEntry(...)` calls in this file use the typed route class
- [ ] No string-route `AccountDetailsScreen.*.route` usages remain outside the file (or the enum/sealed object is deleted)
- [ ] The existing account-details deep link URI still opens the right account (manual check on Android + desktop)
- [ ] `AccountDetailsContentUITest` and the account ViewModel unit tests stay green
