# 10 — (Optional) Adaptive Scenes for tablet / desktop

**What to build:** Once the app runs on `NavDisplay`, use Material 3 Adaptive Nav3 Scenes (`compose-material3-adaptive-navigation3`, already in the catalog) for list-detail layouts on wide windows:
- Reports: the reports list + report detail could replace the hand-made `ReportViewTabletScreen` layout and its custom `NavigationBackHandler`.
- Accounts list + account details.
- Possibly preferences (category list + detail pane).

Entries opt in through metadata (`ListDetailSceneStrategy.listPane()` / `detailPane()`), so phones stay unchanged.

**Blocked by:** 09.

**Status:** needs-triage

- [ ] Decide which screens get list-detail (comment below)
- [ ] Phones behave exactly as before; on wide windows both panes are shown
- [ ] Back behaves correctly in both layouts, including predictive back
