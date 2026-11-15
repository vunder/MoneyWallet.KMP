# 05 — Replace savedStateHandle result passing with an app-owned result mechanism

**What to build:** Remove all 11 `navController.previousBackStackEntry?.savedStateHandle?.set/remove(...)` usages (mostly in `transaction_edit/TransactionEditNavigation.kt`, e.g. the account/category/project/receiver/amount/location selection dialogs) and the `savedStateHandle.getStateFlow` consumer helper in `reports/ReportsNavigation.kt` (around line 349).

For each call site, pick one of:
1. **Call the shared flow ViewModel directly.** Use this when the dialog already shares the editor's ViewModel (see 06). This is the preferred option, and there is then no result to pass at all.
2. **`ResultEventBus`** (Nav3 "results as events" recipe), provided through a `CompositionLocal` at the host. The dialog calls `sendResult(key, value)`, and the caller collects with `ResultEffect(key) { … }`. This approach works the same on Nav2 and Nav3.

TDD: write unit tests for `ResultEventBus` first (send→receive, consume-once, no delivery to a collector registered after consumption, independent keys).

**Blocked by:** None for the bus itself. Call-site migration in transaction edit is easier after 06.

**Status:** needs-triage

- [x] `ResultEventBus` + tests in commonMain/commonTest (in `core/` or `uikit/`, so `reports` can use it)
- [x] No `previousBackStackEntry?.savedStateHandle` / `currentBackStackEntry?.savedStateHandle` usages remain
- [ ] Transaction edit: picking an account, category, project, receiver, amount, split amount or location still updates the editor
- [x] `TransactionEditScreenUITest`, `CurrencyTransferDialogContentUITest` and `ReportDetailsViewModelUnitTest` stay green

## Comments

**Implementation (branch `feature/nav-3-phase-2-seams`):**
- **Option 1 (call the shared ViewModel directly) for every transaction-edit dialog.** A private `editorViewModel()` helper in `TransactionEditNavigation.kt` resolves the editor's ViewModel through `FlowScope` (issue 06): `ScheduledTransactionEditViewModel` or `TransactionEditViewModel`, picked by the editor route's `schedule` flag. The dialogs now set the value on it before closing:
  - account select
  - category select
  - other-account (transfer) select
  - project select
  - receiver select
  - add category / project / receiver
  - amount
  - location

  This removes the editor's seven `PassViaState` readers, and with them the last three `getBackStackEntry(Editor::class)` calls left over from issue 06. The split amount dialog sets the amount directly on `SplitEditViewModel` (scope `SplitEdit`). The helper also replaces the duplicated ViewModel selection in split edit and currency transfer.
- **Option 2 (`ResultEventBus`) only for "transaction changed".** The editor doesn't know who opened it, and the consumer (`ReportTransactionsScreen`) lives in the `reports` module. `uikit/.../navigation/ResultEventBus.kt` contains:
  - `ResultEventBus`: a conflated channel per key, delivered once; a pending result is kept until collected; `removeResult` drops a pending result without cancelling collectors;
  - `LocalResultEventBus`;
  - `ResultEffect`;
  - `ResultKeys.TRANSACTION_CHANGED`.

  `MainNavigation` provides the bus next to the `FlowScope`. Both `PassViaState` helpers (composeApp and reports) are gone.
- **Bugs fixed along the way:**
  - Currency transfer wrote `changed` to `stack[size - 2]`, which is the *editor* entry (the dialog is `size - 1`). The editor was popped right after, so the opener (e.g. report transactions) was never told the data changed. It now sends through the bus.
  - Transaction images resolved `koinViewModel<TransactionEditViewModel>` from the editor entry even for a *scheduled* transaction. The ViewModel key is derived from the requested class, so that created a second, empty `TransactionEditViewModel` instead of reusing the `ScheduledTransactionEditViewModel`. It now uses `editorViewModel()`.
- **Semantics to be aware of:** values are applied immediately in the dialog callback instead of on the editor's next composition (`PassViaState` + `LaunchedEffect`), so slightly earlier but in the same order. A `changed` result sent when the opener doesn't listen for it (any opener except report transactions) stays pending until the next `ReportTransactionsScreen` collects it, which costs at most one extra report refresh. The previous entry-scoped version had no such case. The bus lives in `remember`, so a result that is pending during an Activity recreation is lost. The `savedStateHandle` value used to survive that.
- Out of scope, left untouched: the `"foo"` one-shot guards in `savedStateHandle` (they mark "already initialised", they don't pass results), and the PIN screen's `previousBackStackEntry == null` check in `MainNavigation` (navigation logic, issue 07/09).
- Tests: `ResultEventBusTest` (new, 7 tests):
  - delivered when sent before collecting;
  - delivered when sent while collecting;
  - consumed once;
  - latest pending result wins;
  - a removed result is not delivered;
  - removing doesn't stop an active collector;
  - keys are independent.
- Test runs: the full `:composeApp:desktopTest` (1318) and `:reports:desktopTest` (81) pass, `./gradlew test` passes, and `compileKotlinIosSimulatorArm64` compiles.

**Manual check:**
- Transaction edit: account, category, transfer account, project, receiver, amount, location; add category / project / receiver from the select dialogs; split edit → split amount / category / project; transaction images, for a normal **and** a scheduled transaction
- Report → report transactions → open a transaction → change and save → back: the report transactions refresh. Repeat through currency transfer (transfer between accounts in different currencies), which previously didn't refresh.
