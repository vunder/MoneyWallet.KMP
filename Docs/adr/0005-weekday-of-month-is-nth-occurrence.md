# Weekday-of-month schedules mean the Nth occurrence

"Second Tuesday" of a scheduled transaction (`ScheduleType.EverySomeDayOfWeekOfMonth`) is the second Tuesday of the month, whichever weekday the month starts on. The 2nd-4th used to be found by calendar week, starting from the locale's first day of week, so the same schedule got different dates in different regions, and "First Tuesday" and "Second Tuesday" could be the same day. Saved data must make sense without knowing the locale, see ADR 0004.

Existing schedules move to the new dates, without a migration: an already saved next date stays until the schedule is executed, skipped, or its date or repeat settings are edited; later dates follow the new rule.

Considered: the weekday in the Nth calendar week with a fixed first day of week. It contradicts the labels and the first and last weeks, which already meant occurrences.

Known gap, accepted: schedules sync between devices, and older app versions calculate the old dates until they are updated.
