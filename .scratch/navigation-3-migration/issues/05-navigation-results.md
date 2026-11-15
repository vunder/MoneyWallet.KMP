# 05 — Replace savedStateHandle result passing with an app-owned result mechanism

**What to build:** Remove all 11 `navController.previousBackStackEntry?.savedStateHandle?.set/remove(...)` usages (mostly in `transaction_edit/TransactionEditNavigation.kt`, e.g. the account/category/project/receiver/amount/location selection dialogs) and the `savedStateHandle.getStateFlow` consumer helper in `reports/ReportsNavigation.kt` (around line 349).

For each call site, pick one of:
1. **Call the shared flow ViewModel directly.** Use this when the dialog already shares the editor's ViewModel (see 06). This is the preferred option, and there is then no result to pass at all.
2. **`ResultEventBus`** (Nav3 "results as events" recipe), provided through a `CompositionLocal` at the host. The dialog calls `sendResult(key, value)`, and the caller collects with `ResultEffect(key) { … }`. This approach works the same on Nav2 and Nav3.

TDD: write unit tests for `ResultEventBus` first (send→receive, consume-once, no delivery to a collector registered after consumption, independent keys).

**Blocked by:** None for the bus itself. Call-site migration in transaction edit is easier after 06.

**Status:** needs-triage

- [ ] `ResultEventBus` + tests in commonMain/commonTest (in `core/` or `uikit/`, so `reports` can use it)
- [ ] No `previousBackStackEntry?.savedStateHandle` / `currentBackStackEntry?.savedStateHandle` usages remain
- [ ] Transaction edit: picking an account, category, project, receiver, amount, split amount or location still updates the editor
- [ ] `TransactionEditScreenUITest`, `CurrencyTransferDialogContentUITest` and `ReportDetailsViewModelUnitTest` stay green
