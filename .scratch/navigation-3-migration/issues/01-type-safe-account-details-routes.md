# 01 — Convert account details string routes to type-safe routes

**What to build:** Replace the 16 string-route `composable("…")`/`dialog("…")` destinations in `accounts/presentation/details/AccountDetailsNavigation.kt` with `@Serializable` route classes (still on Nav2). Arguments (`accountId`, the `IntType` args) become constructor properties, and the `navArgument`/`NavType` declarations go away. Update every `navigate("…/$id")` call site and the `popUpTo(AccountDetailsScreen.Details.route + "/{accou…")` calls to use the typed routes. The `{accountId}` deep link must keep working, using `navDeepLink<T>(basePath = …)`.

**Blocked by:** None — can start immediately.

**Status:** needs-triage

- [x] No `composable(`/`dialog(` with a string route remains in `AccountDetailsNavigation.kt`
- [x] `getBackStackEntry(...)` calls in this file use the typed route class
- [x] No string-route `AccountDetailsScreen.*.route` usages remain outside the file (or the enum/sealed object is deleted)
- [x] The existing account-details deep link URI still opens the right account (manual check on Android + desktop)
- [x] `AccountDetailsContentUITest` and the account ViewModel unit tests stay green

## Comments

**Implementation (branch `feature/nav-3-phase-1-typed-routes`):**
- `AccountDetailsScreen` (string routes) has been replaced by the `@Serializable sealed interface AccountDetailsRoutes` in `accounts/domain/AccountDetailsRoutes.kt`. The unused `Duplicate`/`Schedule` routes (their dialogs were commented out) were dropped.
- Every route has an `@SerialName` equal to its former string route. Nav2 builds route patterns from serial names, so the generated patterns (e.g. `account-details/{accountId}`, `account-interest-setup/{accountId}?day={day}&hour={hour}&minute={minute}`) and the analytics screen names tracked in `MainActivity` stay the same. `AccountDetailsRoutesTest` guards this.
- The deep link keeps its literal `uriPattern` (`AccountDetailsRoutes.Details.DEEP_LINK`) instead of `navDeepLink<T>(basePath)`. This matches the existing typed-route precedent in `MainNavigation` (`mwapp://main/{tab}`) and stays byte-identical to the URIs built in `OpenAccountDetailsAction` and `DatabaseMaintenanceProcessor`.
- `RemoveAccount.name` is now URL-encoded by Nav2. Previously an account name containing `/` broke the string route.
- The `accountId` argument name is unchanged, so `AccountDetailsViewModel` still reads it from `SavedStateHandle`.
- Tests: `AccountDetailsRoutesTest` (new, 6 tests). The full `./gradlew test` passes.
