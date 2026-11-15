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

- [ ] Spike result recorded in `## Comments` below (go/no-go plus API adjustments)
- [ ] No direct `navController.getBackStackEntry(` or `previousBackStackEntry` used as a `viewModelStoreOwner` remains in feature code
- [ ] UI test (`runComposeUiTest`): a parent and a child destination receive the same ViewModel instance
- [ ] All existing UI and ViewModel tests stay green
