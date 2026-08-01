# 03 — Wire error handling into transaction totals/counts

**What to build:** The transaction sum and count queries shown alongside the transactions list and the account details screen no longer crash the app when the underlying query throws. `getReviewSum`, `getReviewCount` (in `TransactionsListViewModel`) and `getSumForAccount`, `getCountForAccount` (in `AccountDetailsViewModel`) each apply the shared mechanism from ticket 01 to their Flow, with their own descriptive source label, falling back to a zero/empty value on failure.

**Blocked by:** 01 — Build the shared search-error-handling mechanism.

**Status:** ready-for-agent

- [x] `getReviewSum` applies the shared mechanism, with a source label identifying it, falling back to zero on failure
- [x] `getReviewCount` applies the shared mechanism, with a source label identifying it, falling back to zero on failure
- [x] `getSumForAccount` applies the shared mechanism, with a source label identifying it, falling back to zero on failure
- [x] `getCountForAccount` applies the shared mechanism, with a source label identifying it, falling back to zero on failure
- [x] A search/filter that causes any of the four queries above to throw results in the fallback value and a snackbar, not a crash
