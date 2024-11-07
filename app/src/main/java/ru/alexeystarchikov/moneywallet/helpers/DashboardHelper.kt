package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import java.util.*

class DashboardHelper(locale: Locale, date: LocalDateTime, startMonth: Int) {
    var dayStart: LocalDateTime? = null
        private set
    var dayEnd: LocalDateTime? = null
        private set
    var weekStart: LocalDateTime? = null
        private set
    var weekEnd: LocalDateTime? = null
        private set
    var monthStart: LocalDateTime? = null
        private set
    var monthEnd: LocalDateTime? = null
        private set
    var yearStart: LocalDateTime? = null
        private set
    var yearEnd: LocalDateTime? = null
        private set

    constructor(startMonth: Int) : this(Locale.getDefault(), currentLocalDateTime(), startMonth)

    private fun calculateDates(locale: Locale, date: LocalDateTime, startMonth: Int) {
        var calendar = Calendar.getInstance(locale).apply {
            timeInMillis = date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
            resetTime()
        }
        val currentMonth = calendar[Calendar.MONTH]
        dayStart = Instant.fromEpochMilliseconds(calendar.timeInMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
        calendar.add(Calendar.DATE, 1)
        dayEnd = Instant.fromEpochMilliseconds(calendar.timeInMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
        calendar = Calendar.getInstance(locale).apply {
            timeInMillis = date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
            resetTime()
        }
        var dow = calendar[Calendar.DAY_OF_WEEK]
        if (dow == 1) dow = 8
        var fdow = calendar.firstDayOfWeek
        if (fdow == 1) {
            fdow = 8
            calendar.add(Calendar.DATE, dow - fdow - 1)
        } else {
            calendar.add(Calendar.DATE, -dow + fdow)
        }
        weekStart = Instant.fromEpochMilliseconds(calendar.timeInMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
        calendar.add(Calendar.DATE, 7)
        weekEnd = Instant.fromEpochMilliseconds(calendar.timeInMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
        calendar = Calendar.getInstance(locale).apply {
            timeInMillis = date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
            resetTime()
            this[Calendar.DAY_OF_MONTH] = 1
        }
        monthStart = Instant.fromEpochMilliseconds(calendar.timeInMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
        calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        calendar.add(Calendar.DATE, 1)
        monthEnd = Instant.fromEpochMilliseconds(calendar.timeInMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())

        //year
        calendar.timeInMillis = date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        calendar[Calendar.DAY_OF_MONTH] = 1
        calendar[Calendar.MONTH] = startMonth
        if (startMonth > 0) {
            // If current date is ahead of the start month (current month is after the fiscal month)
            // then we need to get "previous" year results
            if (currentMonth < startMonth)
                calendar.add(Calendar.YEAR, -1)
        }
        yearStart = Instant.fromEpochMilliseconds(calendar.timeInMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
        calendar.add(Calendar.YEAR, 1)
        yearEnd = Instant.fromEpochMilliseconds(calendar.timeInMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
    }

    init {
        calculateDates(locale, date, startMonth)
    }
}
