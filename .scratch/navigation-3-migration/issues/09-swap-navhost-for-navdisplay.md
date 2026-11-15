# 09 — Swap NavHost for NavDisplay

**What to build:** The actual migration. Everything here should be mechanical thanks to 04–08.

- `App.kt` / `MainActivity.kt`: replace `rememberNavController()` with `rememberNavBackStack(navSavedStateConfig, MainRoutes.Main())` and a list-backed `AppNavigator` implementation (from 07).
- `MainNavigation.kt`: replace `NavHost` with a single `NavDisplay` (`DialogSceneStrategy`, saveable-state + ViewModel-store + flow-scope decorators, `entryProvider { … }`).
- Convert each `fun NavGraphBuilder.xNavigation(...)` into `fun EntryProviderScope<NavKey>.xEntries(navigator)`: `composable<T>` → `entry<T>`, `dialog<T>` → `entry<T>(metadata = DialogSceneStrategy.dialog(...))` (with the existing `DialogProperties`), and `backStackEntry.toRoute<T>()` → the `key` lambda parameter.
- Flatten the nested graphs: `RootRoutes.Auth`/`RootRoutes.Main`, `CurrencyRoutes.Root` and the rest.
- **Auth:** the locked state lives outside the back stack, and `PinEnterScreen` renders instead of `NavDisplay` while the app is locked (Nav3 conditional-navigation recipe). Keep the iOS FaceID lifecycle workaround and the `OnLifecycleEvent` relock-on-resume behaviour.
- Implement the Nav3 versions of the flow-scope decorator (06) and the deep link application (04: `navigator.replaceAll(*parsedStack)`).
- Move the `NavHost` enter/exit transitions to the `NavDisplay` transition specs, and check predictive back.
- `ReportViewTabletScreen`: make sure its `NavigationBackHandler` still works together with `NavDisplay`'s back handling.
- Remove `navigation-compose`, `koin-navigation` and `koin-compose-viewmodel-navigation` from all `build.gradle.kts` files (composeApp, androidApp, currencies, loanCalculator, map, projection, reports) and delete `NavTypeExtensions.kt`.

**Blocked by:** 04, 05, 06, 07, 08.

**Status:** needs-triage

- [ ] No `androidx.navigation.` (non-`navigationevent`) imports remain
- [ ] `./gradlew test` green; Android google/huawei/rustore release builds, iOS and desktop build
- [ ] Manual smoke test on Android, iOS and desktop: PIN lock on cold start and on resume, every deep link from 04, process-death restore (Android "Don't keep activities"; on desktop and iOS, restore across recreation), predictive back, all transaction-edit dialogs, report → settings → back, preferences platform sections
- [ ] Analytics screen events verified in debug logs
