# 10 — (Optional) Adaptive Scenes for tablet / desktop

**What to build:** Once the app runs on `NavDisplay`, use Material 3 Adaptive Nav3 Scenes (`compose-material3-adaptive-navigation3`, already in the catalog) for list-detail layouts on wide windows:
- Reports: the reports list + report detail could replace the hand-made `ReportViewTabletScreen` layout and its custom `NavigationBackHandler`.
- Accounts list + account details.
- Possibly preferences (category list + detail pane).

Entries opt in through metadata (`ListDetailSceneStrategy.listPane()` / `detailPane()`), so phones stay unchanged.

**Blocked by:** 09.

**Status:** split into 11, 12, 13

- [x] Decide which screens get list-detail (comment below)
- [ ] Phones behave exactly as before; on wide windows both panes are shown (tracked in 11–13)
- [ ] Back behaves correctly in both layouts, including predictive back (tracked in 11–13)

## Comments

**Decision:** all three screens get adaptive scenes, each as its own task:
- 11 — Preferences list-detail
- 12 — Reports list-detail (replaces `ReportViewTabletScreen`)
- 13 — Accounts list-detail

Shared groundwork lives on `feature/nav-3-phase-5-adaptive-scenes`:
- the `compose-material3-adaptive-navigation3` dependency
- `navigation/ListDetailPanes.kt`
- `rememberAppListDetailSceneStrategy()` in `MainNavigation`'s `sceneStrategies`

It changes nothing on its own, because no entry has pane metadata yet. Each task has its own branch from it: `feature/nav-3-phase-5-adaptive-scenes-11`, `-12` and `-13`. That way each layout can be tested and merged on its own.
