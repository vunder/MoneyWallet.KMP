# 05: The scheduled-payment logic has no tests

**What to build:** The code that turns scheduled transactions into real ones (manual execution,
auto-execution, account interest) is covered by tests against an in-memory database, so a
double-booking or skipped payment fails the build. Today the transactions kit and the
scheduled-transaction processor have no tests.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] Test: executing a due schedule once yields exactly one transaction and advances the next-pay
  date by one period
- [x] Test: running auto-execution twice in a row books only once
- [x] Test: a transfer schedule creates both sides
- [x] Tests run in `./gradlew allTests` (`test` skips composeApp)
