# 06: Rate parsing guesses the separator

**What to build:** The currency-transfer screen accepts exchange rates with either decimal separator
and with grouping separators, and keeps them as exact decimals. Today it retries Double parsing with
swapped separators, so "1,234.5" is rejected and rates lose precision.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] Test: "1,234.5", "1 234,5", "1234.5", "0,0001234" parse to the exact decimal
- [ ] Test: empty or garbage input is rejected without crashing
- [ ] Rate is held as a decimal, not Double
