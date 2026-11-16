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

- [x] No `androidx.navigation.` (non-`navigationevent`) imports remain
- [x] `./gradlew test` green; Android google/huawei/rustore release builds, iOS and desktop build
- [x] Manual smoke test on Android, iOS and desktop: PIN lock on cold start and on resume, every deep link from 04, process-death restore (Android "Don't keep activities"; on desktop and iOS, restore across recreation), predictive back, all transaction-edit dialogs, report → settings → back, preferences platform sections
- [x] Analytics screen events verified in debug logs

## Comments

**Implementation (branch `feature/nav-3-phase-4-navdisplay`, stacked on `feature/nav-3-phase-3-navkeys`), in 4 commits:**

1. **Analytics names (`navigation/ScreenInfo.kt`).** As decided with the user, screen names stay as before. `screenInfo(key)` rebuilds the Navigation 2 route pattern from the key's serializer: serial name, `/{arg}` for arguments without default, `?arg={arg}&…` for arguments with default. It also returns the argument values as strings, as Nav2 reported them. `App.kt` (desktop/iOS) and `MainActivity` (Android) track `topEntries(backStack)` with it, and keep the app-id stripping. Tests: `ScreenInfoTest` (7).
2. **Flow scope decorator (`navigation/FlowScopeNavEntryDecorator.kt`).** This is issue 06's design, following the official Nav3 "Shared ViewModel" recipe:
   - one `ViewModelStoreProvider` keyed by entry content key; a store is cleared only in `onPop` of its own entry;
   - parents are found by type on the back stack;
   - it replaces `rememberViewModelStoreNavEntryDecorator`.

   Two findings:
   - **Content keys:** Nav3's default content key is `"$key:${key::class}"`, an internal function that the decorator mirrors.
   - **`SavedStateHandle` seeding:** Nav2 pre-filled each entry's `SavedStateHandle` with the route arguments, and ViewModels rely on it (e.g. `AccountDetailsViewModel` reads `accountId`). Nav3 only offers provider-wide `defaultArgs`. So each entry's owner is wrapped to add the key's fields (`encodeToSavedState`, same types as Nav2) as `DEFAULT_ARGS_KEY` in its creation extras.

   Tests: `NavDisplayFlowScopeUITest` (6, on a real `NavDisplay`), the Nav3 port of issue 06's test plus `SavedStateHandle` seeding.
3. **The swap:**
   - `MainNavigation` now has one `NavDisplay`:
     - `DialogSceneStrategy`;
     - decorators: saveable state + flow scope;
     - Nav2's default 700 ms fade for push, pop and predictive pop.
   - Each `NavGraphBuilder.xNavigation` is now `EntryProviderScope<NavKey>.xNavigation`. `composable<T>` became `entry<T>`, and `toRoute<T>()` became the entry's key parameter.
   - A local `dialog<T>(dialogProperties)` helper (`navigation/DialogEntry.kt`) keeps the dialog declarations unchanged.
   - Owners: `viewModelStoreOwner = backStackEntry` was dropped (the decorator's owner is the default), and `?: backStackEntry` fallbacks became `LocalViewModelStoreOwner.current`.
   - The four `savedStateHandle["foo"]` one-time guards became `rememberSaveable` flags.
   - **Graphs flattened:**
     - `RootRoutes` (Auth/Main graphs) and `AuthRoutes` were deleted;
     - `PrefsRoutes.Root` and `CurrencyRoutes.Root` were deleted;
     - "open settings/currencies" now navigates to `PrefsRoutes.List` / `CurrencyRoutes.List`.
   - **PIN lock as state:** a `rememberSaveable` `locked` flag shows the PIN screen as an opaque overlay over `NavDisplay`, which stays composed, so entries and their ViewModels survive locking like before. Relock-on-resume and the iOS FaceID workaround are kept. **Fix:** a deep link received while locked now opens under the PIN screen instead of bypassing it (issue 04 note).
   - **Deep links (all platforms through `DeepLinkParser`):**
     - Android: `MainActivity` builds the back stack from the launching intent with `DeepLinkParser.initialBackStack(intent.dataString)`: `[Main(), target]`, or `[Main(tab)]` for main links. That replaces Nav2's automatic intent handling.
     - iOS/desktop: `ExternalUriHandler` pushes the parsed key.
     - `rememberAppBackStack()` = `rememberNavBackStack(navSavedStateConfig, …)`.
     - Tests: 3 new `DeepLinkParserTest` cases.
   - `BackStackNavigator` became generic, so it works on `NavBackStack<NavKey>`.
   - Toolbar back on the first screen calls `onGoBack` (leave the app).
4. **Nav2 removed:**
   - `navigation-compose` was removed from composeApp, androidApp (replaced by `navigation3-runtime`), currencies, loanCalculator, map, projection and reports;
   - `koin-navigation` / `koin-compose-viewmodel-navigation` were removed;
   - deleted: `NavTypeExtensions.kt`, `NavControllerFlowScope.kt`, `NavControllerNavigator.kt` and the Nav2 `FlowScopeUITest`.

**Test runs:**
- The full `:composeApp:desktopTest` (1343) and `:reports:desktopTest` (81) pass with 0 failures.
- `./gradlew test` passes, and `androidApp` compiled for google/huawei/rustore, debug and release.
- `compileKotlinIosSimulatorArm64` and `compileKotlinIosArm64` compile.

**Behaviour differences to check manually:**
- **Android widget/notification links:** they open `[main screen, target]`.
  - **Regression found in manual testing and fixed:** at first each deep link stacked another `MainActivity` instance, so after several links back walked through all of them.
  - **Cause:** Nav2's `handleDeepLink` used to restart the task for `FLAG_ACTIVITY_NEW_TASK` intents (widgets, notifications and shortcuts all set it).
  - **Fix:** `MainActivity.onCreate` does the same. When `DeepLinkParser.restartsTask(uri, newTask, clearTask)` is true, it relaunches itself with `FLAG_ACTIVITY_CLEAR_TASK` and finishes. `ComposableActivityBase` skips content setup for a finishing activity. Tests: 2 new `DeepLinkParserTest` cases.
- **Regression found in manual testing and fixed — built-in reports did not open, only custom ones:**
  - **Cause:** the `SavedStateHandle` seeding encoded keys without `encodeDefaults`. `ReportScreen.configName` (default `""`, used by built-in reports) was therefore missing from `ReportDetailsViewModel`'s `SavedStateHandle`, while Nav2 always passed every argument.
  - **Fix:** the decorator's `SavedStateConfiguration` has `encodeDefaults = true`. This affects every key with default arguments.
  - Test: `NavDisplayFlowScopeUITest.defaultKeyArgumentsAreInTheSavedStateHandle`.
- **Regression found in manual testing and fixed — iOS: no PIN when the app is opened from a shortcut:**
  - **Cause:** the iOS FaceID workaround skipped the next `ON_RESUME` relock after every unlock. After a typed PIN (no FaceID resume follows), it swallowed the real return from background, so the shortcut opened the app unlocked.
  - **Fix:** `PinLockPolicy` locks only on `ON_START` after `ON_STOP`, i.e. a real return from background. A FaceID prompt only pauses the app, so the iOS skip flag is gone. On desktop, losing window focus no longer locks; minimising does.
  - Test: `PinLockPolicyTest` (6 cases).
- **Transitions:** the same 700 ms fade as Nav2's defaults. Predictive back now animates with the same fade.
- **Content keys:** two equal keys on the stack (e.g. the same account details opened twice) would share their saved state and ViewModels, because content keys equal `key:class`. This is rare and not seen in normal flows.
- **Formatting:** `PreferencesNavigation.kt` keeps one extra indentation level from the removed `navigation<Root>` wrapper; Studio's Reformat fixes it.
