# 12 — Adaptive list-detail for reports

**What to build:** Replace the hand-made `ReportViewTabletScreen` with Nav3 adaptive scenes.

Today on `TABLET_LANDSCAPE` / `DESKTOP`, `ReportRoutes.ReportScreen` renders `ReportViewTabletScreen`. That screen uses a `SupportingPaneScaffold` (report main pane, settings supporting pane, transactions extra pane) with its own `SupportingPaneScaffoldNavigator` and `NavigationBackHandler`. The reports list is not shown next to it.

- `ReportRoutes.ReportsListScreen` → `listPane(detailPlaceholder = …)`.
- `ReportRoutes.ReportScreen` → `detailPane()`. Always render `ReportViewPhoneScreen`, without the `DeviceConfiguration` branch.
- `ReportRoutes.ReportTransactionsScreen` and `ReportRoutes.ReportSettingsScreen` → `extraPane()`.
- Delete `ReportViewTabletScreen` along with its `NavigationBackHandler` and `SupportingPaneScaffoldNavigator`.
- This changes the tablet layout: list | report (| settings or transactions) instead of report | settings (| transactions). Confirm that is acceptable before deleting the old screen.
- Selecting another report from the list on a wide window replaces the open report instead of stacking it.
- Keep `ReportDetailsViewModel` shared with the extra panes through `flowScopeOwnerOrNull<ReportRoutes.ReportScreen>()`.
- Keep `ReportsViewModel` shared with the "new report" dialog through `flowScopeOwnerOrNull<ReportRoutes.ReportsListScreen>()`.
- Opening a report from a widget or deep link with no list in the back stack still works.

**Blocked by:** 09. Needs the scene strategy groundwork from 11, or does it itself if it goes first.

**Status:** closed

- [x] Phones behave exactly as before; on wide windows list and report are shown side by side
- [x] Back behaves correctly in both layouts, including predictive back; no custom `NavigationBackHandler` left in reports
- [x] Report → settings → back and report → transactions → transaction → back work in both layouts
- [x] `./gradlew test` green; Android, iOS and desktop build

## Comments

**Implementation notes** (branch `feature/nav-3-phase-5-adaptive-scenes-12`):
- `ListDetailPanes` moved to `uikit` on the phase 5 base branch (same package), because `reports` can't depend on `composeApp`.
- `ReportsListScreen` → list pane with an empty placeholder. `ReportScreen` → detail pane, always `ReportViewPhoneScreen`. `ReportSettingsScreen` / `ReportTransactionsScreen` → extra panes.
- With two partitions (840dp+), Material shows two panes at a time:
  - list | report;
  - once settings or transactions open, report | settings or report | transactions, with the list hidden.
  - On very wide windows this is the same two panes; Material's directive never gives three partitions.
- Picking a report in the list uses `navigate(…, popUpTo = ReportsListScreen::class)`. Opening settings or transactions from the report uses `popUpTo = ReportScreen::class`. So on wide windows they replace each other instead of stacking. On phones the source screen is on top anyway, so the back stack is unchanged.
- A report opened from a widget or deep link (`[Main, ReportScreen]`) has no list below it and stays full screen.
- Deleted `ReportViewTabletScreen` along with its `SupportingPaneScaffoldNavigator` and `NavigationBackHandler`. Dropped the now unused `adaptive-layout`, `adaptive-navigation` and `navigationevent` dependencies from `reports`.
- Layout change accepted after manual testing on desktop and Android (LGTM).
- Behaviour change on tablets and desktop: the "new report" menu is no longer in the report's top bar. As on phones, it is in the settings pane's top bar.
