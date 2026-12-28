package ru.alexeystarchikov.moneywallet.helpers

/*
 * Saved weekdays are fixed and don't depend on locale: 0 is Sunday, 1 is Monday ... 6 is Saturday.
 * Locale only affects the order in selectors and default values. See docs/adr/0004-fixed-budget-weekdays.md
 */

/** Weekday saved by any app version: older ones save Sunday as 7. */
fun normalizeWeekday(value: Int): Int = value.coerceIn(0, 7) % 7

/** All weekdays starting from [firstDayOfWeek] (1 is Monday, 0 and 7 are Sunday). */
fun weekdaysFrom(firstDayOfWeek: Int): List<Int> = List(7) { (firstDayOfWeek + it) % 7 }

/** Name of [weekday] from names ordered from Monday to Sunday, as in `Platform.getWeekNames`. */
fun List<String>.weekdayName(weekday: Int): String = this[(normalizeWeekday(weekday) + 6) % 7]
