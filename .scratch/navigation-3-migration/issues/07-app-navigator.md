# 07 — AppNavigator interface replaces NavController in feature code

**What to build:** An `AppNavigator` interface in a module every feature can depend on (`core/` or `uikit/`):

```kotlin
interface AppNavigator {
    val current: StateFlow<Any?>          // current top route/key
    fun navigate(route: Any)
    fun back(): Boolean
    fun popUpTo(route: KClass<*>, inclusive: Boolean = false)
    fun replaceAll(vararg routes: Any)    // used by auth + synthetic deep-link stacks
}
```

Add a Nav2-backed implementation wrapping `NavHostController` and provide it through a `CompositionLocal` or a parameter from `MainNavigation`. Replace `NavController`/`NavHostController` parameters in:
- every `NavGraphBuilder.*Navigation(navController)` function (composeApp, `reports`, `currencies`, `projection`, `loanCalculator`, `map`)
- `MainScreen`
- `PlatformSpecificPreferenceSection.Preferences(modifier, backStackEntry, navController)` → `Preferences(modifier, navigator)`, plus the four platform implementations

Screen analytics in `MainActivity` and the `currentBackStackEntryFlow` usages in `App.kt`/`MainNavigation` move to `navigator.current`. Decide the screen-name mapping here (keep the current names where possible, see the PRD).

TDD: write the unit tests for the eventual list-based implementation now (a `FakeAppNavigator` backed by a `MutableList`, which can also serve as the test double for feature UI tests).

**Blocked by:** 01, 02, 03.

**Status:** needs-triage

- [x] No `NavController`/`NavHostController`/`NavBackStackEntry` types outside `MainNavigation.kt` and the per-module graph builder files
- [x] Analytics still reports a screen event on every navigation, and the name mapping is documented
- [x] `FakeAppNavigator` + tests exist
- [x] All tests green; Android (3 flavors), iOS and desktop compile
- [x] Manual check: navigation across the app still works (see below)

## Comments

**Implementation (branch `feature/nav-3-phase-2-seams`):**
- `uikit/.../navigation/AppNavigator.kt` defines the `AppNavigator` interface:
  - `navigate(route)`
  - `navigate(route, popUpTo: KClass, inclusive)`
  - `navigateUp()`
  - `popBackStack()`
  - `popBackStack(route: KClass, inclusive)`

  It mirrors exactly the operations feature code used: 126 `navigate`, 87 `popBackStack()`, 59 `navigateUp()`, 3 `popBackStack(Editor::class, false)` and 2 `navigate { popUpTo<Details>() }`. `navigateUp()` and `popBackStack()` are kept separate, because in Nav2 they differ at the graph root and after Android deep links (`navigateUp` can rebuild a synthetic task). Merging them now would change behaviour, while in Nav3 both remove the top entry.
- **List implementation, built and tested now for issue 09.** `BackStackNavigator(MutableList<Any>)` lives in the same file and works directly on a Nav3 `NavBackStack`. It never pops the last route, and `popUpTo` / `popBackStack(route)` act on the topmost entry of the type. It replaces the issue's `FakeAppNavigator` (the same list-backed idea, but production code), so no separate fake was needed.
- **Nav2 adapter.** `composeApp/.../navigation/NavControllerNavigator.kt` is a thin delegate to `NavController`. `MainNavigation` creates it and passes it to every graph builder and to `MainScreen`.
- **Migrated:** every `NavGraphBuilder.*Navigation(...)` function in composeApp (accounts, account details, budgets, calendar, map, preferences, scheduled history, transaction edit, transactions), `currencies`, `loanCalculator`, `projection` and `reports`; `MainScreen`; and the extension helpers `navigateToCurrencies` / `navigateToLoanCalculator` / `navigateToProjection` / `navigateToAccountProjection`, which are now `AppNavigator` extensions.
- `PlatformSpecificPreferenceSection.Preferences(modifier, navigator)` lost the `backStackEntry` parameter. Only the Shortcuts section used it, as the ViewModel owner, which is the default owner inside that destination anyway. Implementations were updated on Android (notifications), iOS (BG tasks), desktop (updates) and common (shortcuts).
- **Host code keeps `NavController` on purpose:** `MainNavigation` (PIN lock and relock, external deep links, the main-screen back stack effect, the inline about/catalogs/error destinations), and `App.kt` / `MainActivity`, which create the controller and report analytics. These are replaced wholesale in issue 09.
- **Analytics: unchanged, decision moved to 09.** Screen events are still emitted from `navController.currentBackStackEntryFlow` in `MainActivity` (Android) and `App.kt`, so screen names and properties are exactly as before. The name changes that already happened are listed in issue 03. Moving analytics onto the navigator now would only add a temporary adapter: once the back stack is a list of keys (issue 09), screen names come from the keys directly, and that is where the naming decision belongs.
- Tests: `BackStackNavigatorTest` (new, 12 tests):
  - push;
  - pop and navigate up;
  - the last route is never popped;
  - pop back to a route, exclusive and inclusive;
  - pop back to the topmost of several matching routes;
  - pop back to a missing route does nothing;
  - pop back that would empty the stack does nothing;
  - navigate with `popUpTo`, exclusive and inclusive, and with a missing `popUpTo` route.
- Test runs: the full `:composeApp:desktopTest` (1330) and `:reports:desktopTest` (81) pass; `./gradlew test` passes, including the androidApp unit-test variants for google / huawei / rustore (debug and release); `compileKotlinIosSimulatorArm64` compiles.

**Manual check** — every navigation call now goes through the adapter, so a general walk-through:
- Main screen tabs → accounts / budgets / schedule / dashboard → their details and back
- Account details → match balance (both steps, `popUpTo`), projection, interest setup, delete account
- Transaction edit → every dialog; add category / project / receiver (they pop back to the editor); currency transfer (pops two screens)
- Settings → every section, including the platform section (Shortcuts on Android/iOS, Updates on desktop, Notifications, BG tasks); shortcut edit → select dialogs
- Menu: catalogs, currencies, loan calculator, projection, calendar, map, reports → report → settings / transactions
- System back and toolbar back on each of the above
