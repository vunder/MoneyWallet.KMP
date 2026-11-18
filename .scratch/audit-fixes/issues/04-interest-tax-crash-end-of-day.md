# 04: Interest tax crashes at the end of the day

**What to build:** Automatic account-interest execution books the income-tax transaction one second
after the interest without crashing. Today adding a second to the time of day overflows at 23:59:59
and throws; interest is already saved, tax is never booked, and the rest of the background run
aborts.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] Test: interest dated 23:59:59 with non-zero income tax produces both interest and tax
  transactions
- [ ] Tax transaction is dated strictly after the interest transaction
