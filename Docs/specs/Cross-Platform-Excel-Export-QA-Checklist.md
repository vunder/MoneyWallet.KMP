## Cross-Platform Excel Export QA Checklist

Use this checklist to complete Stage 5 manual verification for `.xlsx` export.

### Pre-Flight

- [ ] Use a test database with enough data: at least 2 accounts, transfers, tags, splits, memo/contact, and several dates.
- [ ] Ensure export field configuration includes all fields once, then repeat with a subset.
- [ ] Ensure export date range includes at least one split transaction and one transfer.

### iOS Manual Checks

- [ ] Launch app on iOS and export **All accounts** to Excel.
- [ ] Confirm resulting filename ends with `.xlsx`.
- [ ] Open exported file in Numbers (and Excel if available).
- [ ] Verify workbook contains aggregate sheet and per-account sheets.
- [ ] Verify headers match selected field order/visibility.
- [ ] Verify split rows are present after parent transactions.
- [ ] Verify transfer category rendering (e.g. `[AccountName]`) appears correctly.
- [ ] Repeat with **Single account** export.

### Android Manual Checks

- [ ] Export **All accounts** to Excel.
- [ ] Confirm share sheet uses `.xlsx` and opens in a spreadsheet app.
- [ ] Verify sheet names are unique/sanitized for invalid characters.
- [ ] Verify date, amount, tags, notes, contact, and location fields look correct.
- [ ] Repeat with **Single account** export.

### Desktop Manual Checks

- [ ] Export **All accounts** to Excel.
- [ ] Open file in Excel or LibreOffice.
- [ ] Verify workbook structure and row counts look consistent with Android/iOS.
- [ ] Repeat with **Single account** export.

### Cancellation and Robustness

- [ ] Start export and cancel while in progress (all accounts).
- [ ] Confirm UI returns to idle state.
- [ ] Confirm no partial export file remains in exports folder.
- [ ] Repeat cancellation check for single-account mode.

### Large Data Smoke Check

- [ ] Run export on a larger date range/data set.
- [ ] Confirm export completes without crash on each platform used.
- [ ] Open resulting file and spot-check final rows to ensure file is not truncated.

### Exit Criteria (Stage 5)

- [ ] iOS all/single-account exports pass.
- [ ] Android all/single-account exports pass.
- [ ] Desktop all/single-account exports pass.
- [ ] Cancellation leaves no partial files.
- [ ] No blocker bugs found; any minor issues are logged and triaged.

### Notes

- Date:
- Tester:
- Build/commit:
- Findings:
