# 13 — Adaptive list-detail for accounts

**What to build:** On wide windows, show account details next to the accounts list.

The accounts list is not its own destination; it is a tab inside `MainRoutes.Main`. That makes it the hardest of the three cases. Pick one approach while implementing and note it below:
- **A.** `MainRoutes.Main` → `listPane()` and `AccountDetailsRoutes.Details` → `detailPane()`. The whole main screen, with its tabs and bottom bar, becomes the list pane. Only show the split while the accounts tab is active, e.g. via a custom `SceneStrategy` or by reading the active tab. Other tabs must keep full width.
- **B.** Do not use a scene. Handle the split inside the accounts tab, similar to how `CardsContent` already adapts to `DeviceConfiguration`. Account details stay a normal full-screen entry on phones.

Details:
- `AccountDetailsRoutes.Details` uses its own `NavigationBackHandler` in `AccountDetailsScreen` (selection mode). It must keep working with whichever approach is chosen.
- `AccountDetailsRoutes.Confirm` / `Delete` stay dialogs (`DialogSceneStrategy`).
- Opening the transaction editor from details stays a normal full-screen entry.

**Blocked by:** 09. Needs the scene strategy groundwork from 11, or does it itself if it goes first.

**Status:** needs-triage

- [ ] Approach chosen and noted in the comments
- [ ] Phones behave exactly as before; on wide windows the accounts list and details are shown side by side
- [ ] Other main screen tabs are not affected on wide windows
- [ ] Back behaves correctly in both layouts, including predictive back and selection mode in details
- [ ] `./gradlew test` green; Android, iOS and desktop build

## Comments
