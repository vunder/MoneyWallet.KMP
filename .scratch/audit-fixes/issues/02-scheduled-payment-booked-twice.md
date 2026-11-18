# 02: A scheduled payment can be booked twice

**What to build:** Executing a scheduled transaction either fully happens or not at all. Today the
transaction, transfer counterpart, splits, history and advanced next-pay date are separate writes
with no database transaction; if the background worker is killed mid-way, the next run books the
same payment again.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] All writes of one execution run in a single database write transaction
- [x] Test: a failure injected after the transaction insert leaves no transaction and the next-pay
  date unchanged
- [x] Transfer schedules: both sides written or neither
