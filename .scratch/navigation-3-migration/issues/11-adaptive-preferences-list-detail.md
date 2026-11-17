# 11 — Adaptive list-detail for preferences

**What to build:** On wide windows, show the preferences list and the selected section side by side using the Material 3 Adaptive `ListDetailSceneStrategy`.

- Add `compose-material3-adaptive-navigation3` to `composeApp` and put `rememberListDetailSceneStrategy<NavKey>()` in `MainNavigation`'s `sceneStrategies`, before `DialogSceneStrategy` (shared groundwork for 12 and 13 if this goes first).
- `PrefsRoutes.List` → `ListDetailSceneStrategy.listPane(detailPlaceholder = …)`.
- Sections (`Security`, `Application`, `Transactions`, `Confirmations`, `Database`, `Synchronization`, `Analytics`, `PlatformSection`) → `detailPane()`.
- Nested screens opened from a section (`SecurityPinEnter`, `ShortcutEdit`, `DatabaseCsvImport`, `SynchronizationLog`) → `detailPane()` or `extraPane()`. Decide which while implementing and note it below.
- On wide windows, picking a section while another one is open replaces it instead of stacking sections. Phones keep the current push behaviour.
- `MainRoutes.AppAbout` (opened from the list) is shown as a detail pane as well.
- Check the top bar back arrows: the detail pane should not show a back arrow that leaves preferences when the list is visible next to it.

**Blocked by:** 09.

**Status:** needs-triage

- [ ] Phones behave exactly as before; on wide windows the list and the section are shown side by side
- [ ] Back behaves correctly in both layouts, including predictive back
- [ ] Deep links into preferences sections (04) still open correctly in both layouts
- [x] `./gradlew test` green; Android, iOS and desktop build

## Comments

**Implementation notes:**
- `navigation/ListDetailPanes.kt` wraps the Material pane metadata with a `sceneKey` per feature (`PREFERENCES_PANES`). `rememberAppListDetailSceneStrategy()` applies the Material `ListDetailSceneStrategy` only when the list entry sits right below its detail entries (`ListDetailPanes.hasListPane`, unit tested). A section opened without the list underneath stays full screen even on wide windows. That covers deep links (`[Main, Transactions]`), AppAbout from the main menu and the transaction editor's "FNS login" link.
- Nested screens (`SecurityPinEnter`, `ShortcutEdit`, `DatabaseCsvImport`, `SynchronizationLog`) are detail panes too. They replace their section in the detail pane, and back returns to the section. The shortcut pickers stay dialogs.
- The list opens sections with `navigate(route, popUpTo = PrefsRoutes.List::class)`. On wide windows a picked section replaces the open one. On phones the list is on top anyway, so the back stack is unchanged.
- System back uses `BackNavigationBehavior.PopUntilContentChange` (one entry at a time, as on phones). The detail top bar's back arrow pops the section and shows the empty placeholder; it does not leave preferences.
- Two panes only from the Material "expanded" width (840dp), i.e. tablets in landscape and desktop windows.
