# 08: Schedule reminders ignore the one-hour window

**What to build:** The background job sends a "scheduled transactions" reminder at most once per
best-time window, and uses the one-hour window it was written for. Today the "an hour after the
last run" time is built inside `apply { }`, which returns the original value, so it is just the last
run's time. "Last run + 1h is still in the future" becomes "last run's time of day is later than
now", which is false for any earlier run the same day. The check that should suppress a repeat
reminder never fires, so a second reminder can arrive soon after the first when the job runs again
inside the same best-time window. The check also compares only time of day, ignoring the date, and
`(hour + 1) % 24` wraps 23:xx to 00:xx.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] Test: last run 30 minutes ago inside the best-time window, with a reminder sent then → no new reminder
- [ ] Test: last run more than an hour ago → reminder allowed as before
- [ ] The window compares full date-times (last run + 1 hour vs now), not time of day only
