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

- [x] Approach chosen and noted in the comments
- [ ] Phones behave exactly as before; on wide windows the accounts list and details are shown side by side
- [ ] Other main screen tabs are not affected on wide windows
- [ ] Back behaves correctly in both layouts, including predictive back and selection mode in details
- [x] `./gradlew test` green; Android, iOS and desktop build

## Comments

**Approach: A** (branch `feature/nav-3-phase-5-adaptive-scenes-13`). B would take `AccountDetailsRoutes.Details` out of the back stack. Its dialogs (confirm, delete, change category, match balance and the rest) and their `flowScopeOwner<Details>()` ViewModel sharing depend on it being an entry.
- `MainRoutes.Main` → `ListDetailPanes.listPane(ACCOUNTS_PANES, detailPlaceholder = null)`. `AccountDetailsRoutes.Details` → `detailPane(ACCOUNTS_PANES)`.
- New in `ListDetailPanes`: a list pane with `detailPlaceholder = null` gets no placeholder pane. The list stays full screen until a detail is opened (unit tested). So the main screen keeps full width on every tab while no account is open.
- Picking an account uses `navigate(Details, popUpTo = MainRoutes.Main::class)`. On wide windows it replaces the open account; on phones the back stack is unchanged.
- Leaving the accounts tab while details is open beside it closes details (`MainScreen`, on settled page changes; the initial page is skipped). On phones the tab can't change while details is open.
- Whenever details is right above the main screen and the window has two panes, the main screen switches to the accounts tab (`accountDetailsBesideMain`, unit tested). This covers a widget or deep link `[Main, Details]`, and rotating to landscape with details open. Phones in portrait keep the previous tab.

**Account editor as a pane (follow-up request):**
- `AccountRoutes.Edit` → `detailPane(ACCOUNTS_PANES)`.
  - From the list (`[Main, Edit]`), the editor opens next to the main screen. That includes creating a new account.
  - From details (`[Main, Details, Edit]`), the editor replaces details in the right pane, and back returns to details.
  - Phones are unchanged.
- The list opens the editor with `popUpTo = MainRoutes.Main::class`, like account details.
- `accountDetailsBesideMain` also covers the editor: the main screen switches to the accounts tab, and leaving the tab closes the editor.
- **Unsaved changes guard:**
  - `AccountEditViewModel.changed` is set only by user edits that change a value; loading the account doesn't set it. It is cleared by `discardChanges()` and by save. Unit tested.
  - `UnsavedChangesGuard` (unit tested) is shared by the editor and the main screen. It shows a "discard changes?" dialog before leaving the editor through system or predictive back, the back arrow, picking another account or the editor from the list next to it, or leaving the accounts tab. Cancelling a tab switch scrolls back to the accounts tab.
  - New string `account_edit_has_changed` (en/ru/cs). Body and buttons reuse the group editor's strings.
- `AccountGroupEditScreen` keeps its own guard; group editing isn't a pane.

**Regression found in manual testing (fixed):** on an Android phone in landscape, opening an account from the widget showed the dashboard tab next to the account. The widget restarts the task with `[Main(), Details]`, and the main screen started on its first tab.
- Dialogs over details stay dialogs. The transaction editor, account edit and projection open full screen over the split.
- Known look: inside the narrow list pane, `NavigationSuiteScaffold` picks its navigation type from the window size, so it shows a navigation rail rather than a bottom bar.
