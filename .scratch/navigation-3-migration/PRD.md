Status: needs-triage

# Migrate from Navigation 2 (navigation-compose) to Navigation 3

## Problem Statement

The app navigates with Compose Multiplatform `navigation-compose` (Nav2) through a single `NavHost` in `MainNavigation.kt`. Navigation 3 (`org.jetbrains.androidx.navigation3`) is the successor. It treats the back stack as plain observable state owned by the app and gives first-class support for adaptive layouts (Scenes: list-detail, two-pane, dialogs). The Nav3 artifacts are already declared in `gradle/libs.versions.toml` (`navigation3`, `lifecycle-viewmodel-navigation3`, `compose-material3-adaptive-navigation3`), but no code uses them yet.

The current navigation code depends heavily on Nav2-only concepts that have no direct Nav3 equivalent, so a direct one-shot swap would be large and risky:

| Nav2 concept in use | Count | Nav3 situation |
|---|---|---|
| Type-safe `composable<T>` / `dialog<T>` | 25 / 21 | Maps directly to `entry<T>` (+ `DialogSceneStrategy` metadata) |
| String-route `composable("…")` / `dialog("…")` | 15 / 29 | **No string routes in Nav3.** Must become `@Serializable` keys |
| `navArgument` / `NavType` / `typeMap` / `NavTypeExtensions.kt` | 21 / 12 | Disappear: arguments are key constructor properties |
| Nested `navigation<…>` graphs | 4 | **No graphs in Nav3.** Flatten them |
| `navDeepLink` (~11 URI patterns) + `ExternalUriHandler` → `navigate(NavUri)` | 18 | **No built-in deep links in Nav3.** Need our own URI → key parser |
| `getBackStackEntry(...)` / `previousBackStackEntry` as `viewModelStoreOwner` (shared flow ViewModels) | 33 + ~20 | **Each Nav3 entry owns its own ViewModelStore.** Needs an explicit flow-scope mechanism |
| `previousBackStackEntry.savedStateHandle` to return results | 11 | Needs an explicit result-passing mechanism |
| `NavHostController` / `NavController` passed into features, `MainScreen`, `PlatformSpecificPreferenceSection` (android/ios/desktop) | 26 refs | Replace with an app-owned navigator API |
| `currentBackStackEntryFlow` for analytics (`MainActivity`, `App.kt`) and `hasRoute` checks | a few | Observe the back stack list instead |

## Solution

A phased migration in which every phase can be shipped on its own. Phases 1–3 run **on Nav2**. Each one removes a Nav2-specific dependency by putting an app-owned abstraction in its place. Phase 4 then swaps `NavHost` for `NavDisplay` behind those abstractions, so feature code barely changes during the actual swap.

Target shape after migration (one host, one back stack; feature modules contribute entries the same way they now contribute `NavGraphBuilder` extensions):

```kotlin
fun EntryProviderScope<NavKey>.reportsEntries(navigator: AppNavigator) {
    entry<ReportRoutes.ReportsListScreen> { ... }
    entry<ReportRoutes.ReportScreen> { key -> ... }
}

NavDisplay(
    backStack = backStack,                       // rememberNavBackStack(navSavedStateConfig, MainRoutes.Main)
    onBack = { navigator.back() },
    sceneStrategy = DialogSceneStrategy(),
    entryDecorators = listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),
        rememberFlowScopeNavEntryDecorator(),     // app-owned, see issue 06
    ),
    entryProvider = entryProvider {
        mainEntries(navigator); accountsEntries(navigator); budgetsEntries(navigator)
        transactionEditEntries(navigator); transactionsEntries(navigator)
        preferencesEntries(navigator); reportsEntries(navigator)
        currenciesEntries(navigator); projectionEntries(navigator); loanCalculatorEntries(navigator)
        calendarEntries(navigator); mapViewEntries(navigator); scheduledHistoryEntries(navigator)
    }
)
```

The main-screen tabs stay inside `MainScreen` as they are now. They are not navigation destinations and need no per-tab back stacks.

### Phases

1. **Type-safe routes everywhere** (issues 01–03). Convert the remaining 44 string-route destinations to `@Serializable` route classes. This is useful on Nav2 by itself.
2. **App-owned navigation seams** (issues 04–07): a deep link parser, a navigation-result mechanism, flow-scoped ViewModels and an `AppNavigator` interface. Each one starts with a Nav2-backed implementation.
3. **Nav3-ready keys** (issue 08): routes implement `NavKey`, and each module contributes to a polymorphic `SerializersModule`, with a round-trip test.
4. **The swap** (issue 09): `NavDisplay` replaces `NavHost`. Nested graphs are flattened. Auth becomes conditional navigation. Nav3 implementations of the phase-2 seams replace the Nav2 ones. Nav2 and the Koin Nav2 dependencies are removed.
5. **Optional adaptive follow-up** (issue 10): list-detail and two-pane Scenes for tablet and desktop (e.g. reports, accounts).

### Branching & PR workflow

- `feature/nav-3` is the parent (integration) branch for the whole migration.
- **Each phase gets its own branch** before work on that phase starts:

  | Phase | Branch |
  |---|---|
  | 1 (issues 01–03) | `feature/nav-3-phase-1-typed-routes` |
  | 2 (issues 04–07) | `feature/nav-3-phase-2-seams` |
  | 3 (issue 08) | `feature/nav-3-phase-3-navkeys` |
  | 4 (issue 09) | `feature/nav-3-phase-4-navdisplay` |
  | 5 (issue 10, optional) | `feature/nav-3-phase-5-adaptive` |

- Work on a phase is committed to its phase branch (one or more commits per issue).
- **Phase 1** was branched from `feature/nav-3` and merged back into it. **Phase 2** was branched from `feature/nav-3` and is not merged yet.
- **From phase 3 on, branches are stacked:** each phase branch is created from the **previous phase branch** (its parent), not from `feature/nav-3`. The resulting chain is:

  ```
  master <- feature/nav-3 <- feature/nav-3-phase-2-seams <- feature/nav-3-phase-3-navkeys <- feature/nav-3-phase-4-navdisplay <- feature/nav-3-phase-5-adaptive
  ```

  The next phase can start as soon as the previous phase is complete and committed; it does not wait for a merge.
- **Once a phase is complete and all its changes are committed**, suggest creating a PR (GitLab merge request) from the phase branch into its **parent branch** in the chain above (e.g. phase 3 → `feature/nav-3-phase-2-seams`, phase 2 → `feature/nav-3`). Only suggest it: do not create, push or merge it without the user's confirmation.
- If a parent branch gets new commits after a child branch was created, update the child (merge or rebase onto the parent) before opening the child's PR, so the PR only shows the child phase's changes.
- `feature/nav-3` is merged into `master` separately, when the user decides (at the earliest after phase 4).

## Implementation Decisions

- **Single host, single back stack.** One `NavDisplay` in `MainNavigation`. Sections (reports, preferences, transactions, …) are separated only in code, through per-module `EntryProviderScope` extension functions. They don't get separate hosts.
- **Nested graphs are flattened.** `RootRoutes.Auth`/`RootRoutes.Main`, `CurrencyRoutes.Root` and the other `navigation<…>` blocks disappear. Grouping stays only as sealed interfaces of keys.
- **Auth / PIN is conditional navigation, not a graph.** A locked state is held outside the back stack (the Nav3 "conditional navigation" recipe), and `PinEnterScreen` is shown instead of `NavDisplay` while the app is locked. This replaces the `popUpTo(RootRoutes.Auth)` / `navigate(RootRoutes.Auth)` logic and the `hasRoute(AuthRoutes.EnterPin::class)` check in `MainNavigation`.
- **Feature code depends on `AppNavigator`, not on a library type.** `AppNavigator` lives in `core/` (or `uikit/`) so the feature modules (`reports`, `currencies`, `projection`, `loanCalculator`, `map`) can use it. It exposes intent-level operations: `navigate(key)`, `back()`, `popUpTo(key, inclusive)`, `replaceAll(key)` and `current: StateFlow<NavKey?>`. `PlatformSpecificPreferenceSection.Preferences(...)` takes `AppNavigator` instead of `NavBackStackEntry` + `NavHostController`.
- **Deep links:** one `DeepLinkParser` in commonMain maps a URI string to a back stack (a list of keys, for a synthetic back stack). `ExternalUriHandler` stays as is. Its listener calls `navigator.handleDeepLink(uri)`. Android intents, iOS `SceneDelegate`/`AppDelegate` and desktop `main.kt` keep feeding `ExternalUriHandler.onNewUri`. All existing URI patterns (`mwapp://main/{tab}`, account details `{accountId}`, transactions `{reviewType}`, `transaction-edit` + `DEEP_LINK_ROUTE_OLD`, report `{reportType}?configName=…`, preferences `transactions_preferences?scrollTo=…`, `backup-sign-in-error`, `quota-error`) must keep working, including the legacy one.
- **Shared ViewModels across a flow** (transaction editor + its dialogs, account details + sub-screens, report + settings/transactions, budget edit + selection dialogs, preferences security/shortcuts) use an explicit "flow scope". A child entry declares its parent flow key. On Nav2 that resolves to `getBackStackEntry(parent)`. On Nav3 an app-owned `NavEntryDecorator` provides the parent entry's `ViewModelStoreOwner`, and the parent's store is not cleared while children remain on the stack. Call sites use a single helper (e.g. `flowScopedKoinViewModel<VM, ParentKey>()`), never `navController.getBackStackEntry` directly.
- **Returning results:** replace `previousBackStackEntry.savedStateHandle.set(...)` and the `getStateFlow` consumers (including the helper in `ReportsNavigation.kt`) with one result mechanism, keyed per result type. Following the Nav3 "results as events" recipe, it is a `ResultEventBus` provided through a `CompositionLocal`. Where a result really just updates a shared flow ViewModel (most transaction-edit selection dialogs), prefer calling the shared ViewModel directly over passing a result.
- **Saved state on non-Android targets.** iOS and desktop have no reflection, so `rememberNavBackStack` needs a `SavedStateConfiguration` with a polymorphic `SerializersModule` listing every `NavKey`. Each module exposes its own `SerializersModule` fragment (e.g. `reportsNavKeys`), and `composeApp` combines them.
- **Koin:** keep resolving ViewModels with `koinViewModel()` inside entries (the Nav3 `rememberViewModelStoreNavEntryDecorator` provides the `ViewModelStoreOwner`). Remove `koin-navigation` / `koin-compose-viewmodel-navigation` once nothing uses them. Koin's experimental Nav3 entry-provider DSL is **not** adopted in this migration (see Out of Scope).
- **Analytics screen names.** `MainActivity` currently tracks `destination.route` (with the application ID stripped) and its arguments. After the swap, screen names come from the key (a stable `screenName` on each key or a mapping function). Keep the current names where possible so dashboards stay continuous, and record any name changes.
- **Transitions:** set the existing enter/exit animations from `NavHost` as `NavDisplay` defaults (`transitionSpec`/`popTransitionSpec`/`predictivePopTransitionSpec`), and override them per entry through metadata where needed.

## Testing Decisions

Following the repo's TDD workflow (CLAUDE.md), each seam gets its failing tests first, in `commonTest`:

- **`DeepLinkParser`:** table-driven unit tests, one row per existing URI pattern (legacy `DEEP_LINK_ROUTE_OLD` included), each asserting the exact resulting key list. These are written **before** the swap so that both Nav2 and Nav3 implementations must pass them.
- **`AppNavigator`:** unit tests against the Nav3 implementation, which is a plain list (navigate, back, popUpTo inclusive/exclusive, replaceAll, no-op back on the root). The Nav2-backed implementation is covered only by the existing UI tests.
- **Result mechanism:** unit tests for send, receive and consume-once semantics.
- **Flow scope:** a UI test (`runComposeUiTest`, per ADR 0001 `docs/adr/0001-kmp-ui-tests-in-commontest.md`) showing that a child entry gets the **same** ViewModel instance as its parent flow entry, and that the instance is cleared when the parent leaves the stack.
- **Saved state:** a round-trip test that encodes and decodes a back stack containing at least one instance of every `NavKey` through the combined `SavedStateConfiguration`. It fails if a key is not registered, which catches "forgot to register the key" crashes on iOS and desktop.
- **Existing tests:** ViewModel unit tests that use `SavedStateHandle` stay unchanged. ViewModels keep receiving `SavedStateHandle` through the ViewModel decorator. The existing screen UI tests in `commonTest` must stay green after every phase.
- **Manual smoke tests per phase:** on Android (all three flavors build), iOS and desktop, check the PIN lock on resume, every deep link, process-death restore (Android "Don't keep activities"), predictive back, and each dialog flow in transaction edit.

## Out of Scope

- Per-tab back stacks for the main screen (tabs remain inside `MainScreen`).
- Adaptive Scenes (list-detail / two-pane): tracked as optional issue 10, not required for the migration.
- Koin's experimental Nav3 entry-provider DSL (`koinEntryProvider`/`navigation<T>` in Koin modules). It can be revisited after the migration.
- Redesigning `FlowBus`/`GlobalBus` cross-component events.
- Changing ViewModel internals that use `SavedStateHandle` for their own state.
- Converting inline `ModalBottomSheet` usages (24) into navigation destinations.

## Risks / Open Questions

- **Library compatibility:** check that `cmp-navigation3 = 1.2.0`, `lifecycle-viewmodel-navigation3` and `adaptive-navigation3` work with Compose Multiplatform 1.10.3 and Kotlin 2.3.20 on all three targets before phase 4. Do a spike build first.
- **Flow-scope decorator lifetime:** Nav3 clears an entry's ViewModelStore when that entry is popped. The decorator must keep a parent's store alive while its children are on the stack, and must keep shared ViewModels from leaking when the whole flow is popped at once. This is the riskiest piece and deserves a spike (part of issue 06).
- **`runBlocking` in the PIN entry** (`MainNavigation`, `useBiometrics.first()`): leave the behaviour unchanged, and don't move it into code that recomposes more often.
- **iOS FaceID lifecycle workaround** (`shouldNavigateToAuthentication` / `useAuthenticationNavGraph` in `MainNavigation`): re-check it once auth becomes a state flag instead of a graph.
- **Analytics continuity:** decide whether screen names may change (see Implementation Decisions).
- **Effort estimate:** roughly 1–3 weeks in total. Phase 1 is mechanical; issues 06 and 09 carry most of the risk.

## Further Notes

- The Nav3 guidance used for this plan is the `navigation-3` skill at `.android-studio/skills/navigation-3/SKILL.md`, specifically its recipes for migration, conditional navigation, deep links (synthetic back stack), dialogs, results as events and modular Koin.
- Entry points touched: `App.kt` (desktop/iOS `rememberNavController`), `androidApp/.../MainActivity.kt` (Android `rememberNavController` + analytics), `main_screen/MainNavigation.kt` (the `NavHost`) and `main_screen/MainScreen.kt`.
