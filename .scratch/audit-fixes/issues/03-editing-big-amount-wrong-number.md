# 03: Editing a big amount shows a wrong number

**What to build:** Opening an existing amount in the amount keypad shows exactly the stored value.
Today it passes through Double and Int: amounts above 2,147,483,647 are clamped (3,000,000,000 VND
loads as 2,147,483,647, and saving stores the wrong value), and a leading-zero decimal (1.05) is
counted as one fractional digit, breaking backspace and display.

**Blocked by:** None (can start immediately)

**Status:** done (ad06411ea)

- [x] Test: 3,000,000,000 (0 decimals) loads and saves back unchanged
- [x] Test: 1.05 shows 1.05; one backspace gives 1.0
- [x] Loading uses decimal arithmetic only (no Double/Int round-trip)
