# 06 — Flow-scoped shared ViewModels behind one helper

**What to build:** Every place that resolves a ViewModel from another destination's back stack entry (about 33 `remember(backStackEntry) { navController.getBackStackEntry(Parent) }` and about 20 `koinViewModel(viewModelStoreOwner = navController.previousBackStackEntry!!)`) goes through **one** helper, for example:

```kotlin
@Composable
inline fun <reified VM : ViewModel, reified Parent : Any> flowScopedKoinViewModel(): VM
```

The Nav2 implementation resolves `getBackStackEntry<Parent>()`. The Nav3 implementation (done in 09) reads the parent's `ViewModelStoreOwner` from a `CompositionLocal` provided by an app-owned `NavEntryDecorator`, which must keep the parent store alive while its children are on the stack.

Affected flows: transaction editor (+ selection dialogs, split edit, currency transfer, location); account details (+ sub-screens); transactions list (+ sub-screens); reports (list → report → settings/transactions); budgets (edit + category/project/account/receiver dialogs); preferences (security mode, shortcuts and the `previousBackStackEntry!!` screens); `MainRoutes.Main` as the scope for `MainViewModel` (`AppAbout` etc.).

Replacing `previousBackStackEntry!!` with an explicit parent key also fixes a latent crash/mis-scoping risk when such a screen is opened from a deep link or synthetic back stack.

**Spike first (time-boxed):** prototype the Nav3 decorator on a branch with one flow (transaction editor + one dialog) to make sure the lifetime semantics hold before committing to the helper's API.

**Blocked by:** 01, 02, 03 (parents must be typed routes).

**Status:** needs-triage

- [x] Spike result recorded in `## Comments` below (go/no-go plus API adjustments)
- [x] No direct `navController.getBackStackEntry(` or `previousBackStackEntry` used as a `viewModelStoreOwner` remains in feature code
- [x] UI test (`runComposeUiTest`): a parent and a child destination receive the same ViewModel instance
- [x] All existing UI and ViewModel tests stay green
- [ ] Manual check of the affected flows (see list below)

## Comments

**Spike — go.** Done as a design check against the official Nav3 "Shared ViewModel" recipe (`kb://android/guide/navigation/navigation-3/recipes/sharedviewmodel`), not as code. Nav3 deps are not in the build until issue 08/09, and the recipe already answers the open question. The recipe's `SharedViewModelStoreNavEntryDecorator` keeps all entry `ViewModelStore`s in one `ViewModelStoreProvider` keyed by `contentKey`, clears a store only in `onPop` of *that* entry, and gives a child its parent's store through `rememberViewModelStoreOwner(parentContentKey, provider)`. So the parent's store lives as long as the parent is on the stack, whether or not children are, which is the lifetime the risk section of the PRD asked for.

API adjustments derived from it:
- **Parent lookup by type on the back stack, not by a fixed key.** The recipe declares the parent's content key in the child's metadata. Here many children don't know it: e.g. `AccountDetailsRoutes.Confirm` doesn't carry the `accountId`, and the budget delete dialog has two possible parents. The Nav3 decorator (issue 09) therefore receives the back stack and resolves "the topmost entry below me whose key is one of the parent types", the same semantics as Nav2 `getBackStackEntry<T>()`. It replaces `rememberViewModelStoreNavEntryDecorator`, so that one provider owns every entry's store.
- **The helper returns the owner, not the ViewModel.** `koinViewModel<VM>(viewModelStoreOwner = flowScopeOwner<Parent>())` keeps Koin out of `uikit` and keeps every call site's existing `koinViewModel` arguments.
- **The parent's route is needed too.** Two transaction-edit dialogs (split edit, currency transfer) pick `ScheduledTransactionEditViewModel` vs `TransactionEditViewModel` from the editor's `schedule` argument, hence `flowScopeRoute<Parent>()`. In Nav3 this is simply the parent `NavKey`.

**Implementation (branch `feature/nav-3-phase-2-seams`):**
- `uikit/.../navigation/FlowScope.kt` contains the nav-agnostic API: the `FlowScope` interface, `LocalFlowScope`, `flowScopeOwner<Parent>()` / `flowScopeOwner(vararg parents)`, `flowScopeOwnerOrNull<Parent>()` and `flowScopeRoute<Parent>()`. `uikit` now depends on `lifecycle-viewmodel-compose`, so that it can see `ViewModelStoreOwner`.
- `composeApp/.../navigation/NavControllerFlowScope.kt` is the Nav2 implementation. It returns the topmost entry in `navController.currentBackStack` whose destination `hasRoute` one of the parent types, resolved once per calling entry with `remember`. `MainNavigation` provides it around the `NavHost`: the public `MainNavigation` now wraps the unchanged body, renamed `MainNavigationContent`.
- Migrated call sites:
  - Account details: 10 dialogs, plus remove-account and the two match-balance dialogs (`previousBackStackEntry!!`) → `Details`.
  - Transactions list: 10 dialogs → `List`.
  - Budgets: delete → `Main` or `List` (it is opened from both), and 6 edit dialogs → `Edit`.
  - Preferences:
    - PIN entry → `Security`, falling back to its own entry as before.
    - Shortcut edit → the shortcuts `PlatformSection`.
    - 4 shortcut select dialogs → `ShortcutEdit`.
  - Transaction edit:
    - Editor → `Main` (QR scan ViewModel).
    - Split edit and currency transfer → `Editor` (owner and route).
    - Split category/project select → `SplitEdit`.
    - Transaction images → `Editor`.
  - App about → `Main`.
  - Reports: 4 sites → `ReportsListScreen` / `ReportScreen`, falling back to their own entry as before.
- Side benefit: the former `previousBackStackEntry!!` sites were re-evaluated on every recomposition, so the owner could change (or `!!` crash) while the back stack changed during exit animations. Now they are resolved once per entry.
- **Left for issue 05:** `AddCategory` / `AddProject` / `AddReceiver` still call `getBackStackEntry(Editor::class)`. They do so only to write a result into the editor's `savedStateHandle`, not as a ViewModel owner.
- Tests: `FlowScopeUITest` (new, 5 UI tests):
  - the child shares the parent's ViewModel but keeps its own;
  - the nearest of several parent types is used;
  - a missing parent gives `null`;
  - the child reads the parent's route;
  - the shared ViewModel survives popping the child and is cleared when the parent is popped.
- Test runs: the full `:composeApp:desktopTest` (1311) and `:reports:desktopTest` (81) pass, `./gradlew test` passes (Android compile of `uikit`, `reports` and `composeApp`), and `compileKotlinIosSimulatorArm64` compiles.

**Manual check — flows whose ViewModel scoping changed:**
- Account details: multi-select actions (confirm, delete, change/clear category/project/receiver/tags, remove location), delete account, match balance (both steps), interest setup
- Transactions list: the same multi-select actions
- Budgets: delete from the main screen tab **and** from the budgets list; edit → limit / date range / categories / projects / accounts / receivers
- Preferences: security enable/disable/change PIN; shortcuts → edit → category/receiver/account/project select
- Transaction edit: split edit (+ category/project select), currency transfer, transaction images, scanning a QR code into the editor
- Reports: report on tablet/desktop layout, report settings → "new report", report transactions
- About screen (uses the main screen's ViewModel)
