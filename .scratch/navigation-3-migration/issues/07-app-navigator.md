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

- [ ] No `NavController`/`NavHostController`/`NavBackStackEntry` types outside `MainNavigation.kt` and the per-module graph builder files
- [ ] Analytics still reports a screen event on every navigation, and the name mapping is documented
- [ ] `FakeAppNavigator` + tests exist
- [ ] All tests green; Android (3 flavors), iOS and desktop compile
