# PRD: One-time budget

## Problem

A user planning a trip wants the expected trip spending reflected in Projection. A one-time
scheduled transaction is a poor fit: it shows one large "future payment" that never happens as
such, and the user has to edit it after every real payment. The user wants a budget for the trip:
an amount and a date range, actual spent/left during the trip, and the remainder counted in
Projection.

## Solution

A new budget type `OneTime`: a budget with an absolute date range and no recurrence. It reuses the
existing Budget entity, screens, transaction filters and balance recalculation.

## Decisions

### Model
- Add `BudgetType.OneTime` to the existing `Budget` entity (no new table).
- Add two nullable columns holding absolute start/end dates (existing `StartDate`/`EndDate` are
  period offsets and keep that meaning). Requires a Room migration (inline SQL, no shared helpers)
  and the matching sync schema change.
- The type is chosen at creation only; switching an existing budget to/from `OneTime` is blocked.

### Transaction selection
- Same filters as regular budgets (categories, optional accounts/projects/receivers/tags),
  restricted to the absolute date range.
- For `OneTime` only, an empty category list means all expense categories.
- A transaction counts in every budget it matches (no exclusivity between budgets).

### Spent / left
- Uses the existing cached `balance`, recalculated on each payment.
  `BudgetTypeHelper` and `TransactionsWatcherService` must support the absolute range and the
  empty-categories rule.

### Projection (global and per-account)
- Remaining amount = `max(0, limit − balance)`.
- The remainder is prorated by days across the months the budget range covers, counting only the
  days from today (or from start, if in the future) to the end date.
- A budget contributes only to months within its range: a budget starting next month adds nothing
  to the current month.
- Per-account projection follows the existing rule: a budget with no linked accounts counts in full
  on every account; linked budgets count on each linked account.
- Months without scheduled transactions get a group when budgets contribute (already fixed for all
  budget types, see below).

### Lifecycle and visibility
- Upcoming (start in future): visible in Budgets now, spent 0.
- Active: shown in the main Budgets list in the user's custom order.
- Completed (today after end date): hidden from the main list and from Projection; kept in the DB;
  shown in a collapsed "Completed" section at the bottom of Budgets, newest end date first, where it
  can be reviewed or deleted.

### Details screen
- No back/forward period navigation for `OneTime`; always shows the budget's own range.

### Editor
- Selecting "One-time" replaces the period offset selectors with start and end date pickers.
- Validation: end ≥ start; start may be in the past; end may not be in the past on creation.
- Limit and dates are editable later; balance is recalculated.

### Sync compatibility
- Shipped in a single release. Already released versions crash (`IndexOutOfBoundsException` in
  `BudgetTypeTypeConverter`) when they read a synced `OneTime` budget; accepted, users must update
  all devices.
- From this release the converter maps unknown type values to `Monthly` instead of throwing.
- New columns `PeriodStart`/`PeriodEnd` are added to `Budget` and `HistoryBudget` (Migration36).
  The sync server schema is updated separately (server repository).

### Platforms
- Shared commonMain code: Android (all flavors), iOS, Desktop.

## Already done
- Projection month buckets: global and per-account projection now create a month group for months
  with no scheduled transactions when budgets contribute to them
  (`ProjectionBudgetCalculator.getProjectionMonths`).

## Out of scope / follow-ups
- Split-transaction budget query ignores receiver and tag filters
  (`BudgetBalanceHelper.kt:98-129`) — possible existing bug.
- Projection running balance does not subtract budget amounts (only group totals include them) —
  existing behavior, unchanged.
- Splitting an account-less budget across accounts in per-account projection.
