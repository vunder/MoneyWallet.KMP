# 09: Transfer amount parsing guesses the separator

**What to build:** On the currency-transfer screen, the destination amount the user types is parsed
the same way as the exchange rate (issue 06): either decimal separator, grouping by three, kept as an
exact decimal. Today the amount field still has its own copy of the old parser. It retries Double
parsing with swapped separators, so "1,234.5" is rejected with an amount error, and the parsed value
goes through Double, so large or long amounts lose digits before the exchange rate is recalculated
from them.

**Blocked by:** None (issue 06 is done; its `parseRate` is the parser to reuse)

**Status:** ready-for-agent

- [ ] Test: typing "1,234.5" and "1 234,5" sets the destination amount to exactly 1234.5
- [ ] Test: "4,1.1", "abc" and empty input set the amount error and leave the amount unchanged
- [ ] The amount field and the rate field share one parser; the old copy and the private `removeSpaces` helper are gone if nothing else uses them
- [ ] The typed amount is compared and stored as a decimal, not Double
