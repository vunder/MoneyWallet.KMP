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

**Status:** needs-triage

- [ ] Phones behave exactly as before; on wide windows list and report are shown side by side
- [ ] Back behaves correctly in both layouts, including predictive back; no custom `NavigationBackHandler` left in reports
- [ ] Report → settings → back and report → transactions → transaction → back work in both layouts
- [ ] `./gradlew test` green; Android, iOS and desktop build

## Comments
