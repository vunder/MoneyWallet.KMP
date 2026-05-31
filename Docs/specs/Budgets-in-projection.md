# Budgets In Projection

## Goal

Update the `projection` module so `ProjectionScreen` includes budgets in monthly spending and displays a budget amount after each month's scheduled transactions.

## Scope

- Include all budget types in monthly budget contribution:
  - `Monthly` -> `limit`
  - `Yearly` -> `limit / 12`
  - `Weekly` -> `limit * actualWeeksInMonth`
- Show month budget amount after the month transaction list.
- Include budget amount in month spending info shown in group header.

## Out Of Scope

- Changing existing overall projected balance logic.
- Altering transaction expansion logic for scheduled items.
- Redesigning projection screen visuals.

## Implementation Steps

### 1) Domain model changes

1. Update `ProjectionGroup` with two new fields:
   - `budgetAmount: String`
   - `monthSpendingAmount: String`
2. Keep backward-compatible structure for current consumers by replacing usages of `amount` with `monthSpendingAmount` in UI.

### 2) Projection data pipeline changes

1. In `ProjectionViewModel`, combine scheduled projection flow with `database.budgetDao.allObservable`.
2. Add helper methods:
   - monthly budget conversion by budget type.
   - weeks-in-month calculation using `ceil(daysInMonth / 7)` (equivalent to 4 for 28-day month, otherwise 5).
3. For each projection month group:
   - Compute scheduled month total (existing behavior).
   - Compute budget month total from all budgets after conversion.
   - Convert budget totals to main currency using currency rate.
   - Compute `monthSpendingAmount = scheduledMonthTotal + budgetMonthTotal`.
4. Populate `ProjectionGroup` with:
   - `monthTitle`
   - `budgetAmount`
   - `monthSpendingAmount`
   - existing `balance`

### 3) UI changes

1. Update `ProjectionScreen` to pass `monthSpendingAmount` into `ProjectionGroupItem` amount parameter.
2. Render a budget row after month transaction items with the month `budgetAmount`.
3. Keep sticky headers and summary cards unchanged.

### 4) Localization changes

1. Add a new projection string key for budget row label:
   - `projection_budgets`
2. Add translations in:
   - `projection/src/commonMain/composeResources/values/strings.xml`
   - `projection/src/commonMain/composeResources/values-ru/strings.xml`
   - `projection/src/commonMain/composeResources/values-cs/strings.xml`

### 5) Testing

1. Extend `ProjectionViewModel` tests to validate budget conversion:
   - monthly unchanged
   - yearly divided by 12
   - weekly multiplied by actual weeks in month
2. Validate month spending includes both scheduled and budget amounts.
3. Run targeted test/compile checks for modified modules.

## Risks And Notes

- Projection tests currently have minimal coverage and may require additional mocks for budget and currency dependencies.
- Weekly budget conversion uses a simplified month model (`ceil(days/7)`), intentionally matching requested behavior.

## Acceptance Criteria

- Projection month header spending reflects scheduled transactions plus budget contribution.
- Each month section shows a budget amount row after transaction items.
- All budget types are included with agreed conversion rules.
- String resources are added for all projection locales.
- Build/tests pass for impacted code.
