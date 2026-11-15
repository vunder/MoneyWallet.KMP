# 02 — Convert transactions list string routes to type-safe routes

**What to build:** Replace the 11 string-route destinations in `transactions/presentation/TransactionsNavigation.kt` with `@Serializable` route classes (still on Nav2). `reviewType` becomes a constructor property. Update all `navigate(...)` callers, including any from `MainScreen`, the dashboard and reports. The `mwapp://…/{reviewType}` deep link must keep working.

**Blocked by:** None — can start immediately (independent of 01).

**Status:** needs-triage

- [ ] No string-route destinations remain in `TransactionsNavigation.kt`
- [ ] `getBackStackEntry(...)` calls use the typed route class
- [ ] `TransactionsScreen.*.route` string usages are gone project-wide
- [ ] The transactions deep link still opens the list with the right review type
- [ ] `TransactionsListScreenUITest`, `TransactionsListContentUITest` and `TransactionsListViewModelUnitTest` stay green
