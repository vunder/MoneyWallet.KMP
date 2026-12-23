package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.atTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.until

fun LocalDateTime.daysInMonth(): Int {
    val start = LocalDate(year, month, 1)
    val end = start.plus(1, DateTimeUnit.MONTH)
    return start.until(end, DateTimeUnit.DAY).toInt()
}

fun LocalDate.daysInMonth(): Int {
    val start = LocalDate(year, month, 1)
    val end = start.plus(1, DateTimeUnit.MONTH)
    return start.until(end, DateTimeUnit.DAY).toInt()
}

fun LocalDate.atEndOfDay() = atTime(23, 59, 59, 999_999_999)

fun LocalDate.backToMonth(month: Int): LocalDate =
    if (this.month.number == month)
        this
    else {
        val maxDay = day.coerceAtMost(LocalDate(year, month, 1).daysInMonth())
        if (this.month.number > month)
            LocalDate(year, month, maxDay)
        else
            LocalDate(year, month, maxDay).minus(1, DateTimeUnit.YEAR)
    }

/** UTC midnight milliseconds, the format used by Material3 DatePicker. */
fun LocalDate.toEpochMilliseconds() =
    this.atTime(0, 0)
        .toInstant(UtcOffset.ZERO)
        .toEpochMilliseconds()

fun LocalDateTime.Companion.fromEpochMilliseconds(milliseconds: Long) =
    kotlin.time.Instant.fromEpochMilliseconds(milliseconds)
        .toSystemLocalDateTime()

/** Inverse of [LocalDate.toEpochMilliseconds]: decodes in UTC, not in the system time zone. */
fun LocalDate.Companion.fromEpochMilliseconds(milliseconds: Long) =
    kotlin.time.Instant.fromEpochMilliseconds(milliseconds)
        .toLocalDateTime(TimeZone.UTC)
        .date

fun LocalDate.isoWeekNumber(): Int {
    if (firstWeekInYearStart(year + 1) < this)
        return 1

    val currentYearStart = firstWeekInYearStart(year)
    val start =
        if (this < currentYearStart)
            firstWeekInYearStart(year - 1)
        else
            currentYearStart

    val currentCalendarWeek = start.until(this, DateTimeUnit.WEEK) + 1

    return currentCalendarWeek.toInt()
}

private fun firstWeekInYearStart(year: Int): LocalDate {
    val jan1st = LocalDate(year, 1, 1)
    val previousMonday = jan1st.minus(jan1st.dayOfWeek.ordinal, DateTimeUnit.DAY)

    return if (jan1st.dayOfWeek <= DayOfWeek.THURSDAY)
        previousMonday
    else
        previousMonday.plus(1, DateTimeUnit.WEEK)
}

/** First day of the week containing this date; [firstDayOfWeek] is an ISO day number, Sunday is 7 or 0 */
fun LocalDate.startOfWeek(firstDayOfWeek: Int): LocalDate =
    minus((dayOfWeek.isoDayNumber - firstDayOfWeek + 7) % 7, DateTimeUnit.DAY)
