package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.until

fun currentLocalDateTime(): LocalDateTime =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

fun LocalDateTime.daysInMonth(): Int {
    val start = LocalDate(year, month, 1)
    val end = start.plus(1, DateTimeUnit.MONTH)
    LocalTime
    return start.until(end, DateTimeUnit.DAY)
}

fun LocalDate.daysInMonth(): Int {
    val start = LocalDate(year, month, 1)
    val end = start.plus(1, DateTimeUnit.MONTH)
    return start.until(end, DateTimeUnit.DAY)
}

fun java.time.YearMonth.toLocalDate() = LocalDate(year, month, 1)

fun LocalDate.atEndOfDay() = atTime(23, 59, 59, 999_999_999)

fun LocalDate.backToMonth(month: Int): LocalDate =
    if (monthNumber == month)
        this
    else if (monthNumber > month)
        LocalDate(year, month, dayOfMonth)
    else
        LocalDate(year, month, dayOfMonth).minus(1, DateTimeUnit.YEAR)

fun LocalDateTime.toDate(): java.util.Date =
    java.util.Date(this.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds())

fun LocalDate.toDate() = this.atTime(0, 0).toDate()

fun java.util.Date.toLocalDateTime() = kotlinx.datetime.Instant.fromEpochMilliseconds(this.time)
    .toLocalDateTime(TimeZone.currentSystemDefault())

fun LocalDate.toEpochMilliseconds() =
    this.atTime(0, 0)
        .toInstant(UtcOffset.ZERO)
        .toEpochMilliseconds()

fun LocalDateTime.Companion.fromEpochMilliseconds(milliseconds: Long) =
    kotlinx.datetime.Instant.fromEpochMilliseconds(milliseconds)
        .toLocalDateTime(TimeZone.currentSystemDefault())

fun LocalDate.Companion.fromEpochMilliseconds(milliseconds: Long) =
    LocalDateTime.fromEpochMilliseconds(milliseconds)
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

    return currentCalendarWeek
}

private fun firstWeekInYearStart(year: Int): LocalDate {
    val jan1st = LocalDate(year, 1, 1)
    val previousMonday = jan1st.minus(jan1st.dayOfWeek.ordinal, DateTimeUnit.DAY)

    return if (jan1st.dayOfWeek <= DayOfWeek.THURSDAY)
        previousMonday
    else
        previousMonday.plus(1, DateTimeUnit.WEEK)
}