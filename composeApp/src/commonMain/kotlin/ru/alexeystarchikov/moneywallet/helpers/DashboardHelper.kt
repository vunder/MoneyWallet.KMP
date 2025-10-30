package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.currentPlatform

class DashboardHelper(locale: String, date: LocalDateTime, startMonth: Int) {
    lateinit var dayStart: LocalDateTime
        private set
    lateinit var dayEnd: LocalDateTime
        private set
    lateinit var weekStart: LocalDateTime
        private set
    lateinit var weekEnd: LocalDateTime
        private set
    lateinit var monthStart: LocalDateTime
        private set
    lateinit var monthEnd: LocalDateTime
        private set
    lateinit var yearStart: LocalDateTime
        private set
    lateinit var yearEnd: LocalDateTime
        private set

    constructor(startMonth: Int) : this(
        locale = "${currentPlatform.language}-${currentPlatform.country}",
        date = currentLocalDateTime(),
        startMonth = startMonth
    )

    private fun calculateDates(locale: String, date: LocalDateTime, startMonth: Int) {
        var calendar = date.date
        dayStart = calendar.atTime(0, 0)
        calendar = calendar.plus(1, DateTimeUnit.DAY)
        dayEnd = calendar.atTime(0, 0)
        calendar = date.date
        val dow = calendar.dayOfWeek.isoDayNumber
        val fdow = currentPlatform.getFirstDayOfWeek(locale)
        calendar = if (fdow > dow)
            calendar.minus(fdow - dow + 1, DateTimeUnit.DAY)
        else
            calendar.minus(dow - fdow, DateTimeUnit.DAY)
        weekStart = calendar.atTime(0, 0)
        calendar = calendar.plus(1, DateTimeUnit.WEEK)
        weekEnd = calendar.atTime(0, 0)
        calendar = LocalDate(date.year, date.month, 1)
        monthStart = calendar.atTime(0, 0)
        calendar = LocalDate(calendar.year, calendar.month, calendar.daysInMonth())
        calendar = calendar.plus(1, DateTimeUnit.DAY)
        monthEnd = calendar.atTime(0, 0)

        //year
        calendar = LocalDate(date.year, startMonth + 1, 1)
        if (startMonth > 0) {
            // If current date is ahead of the start month (current month is after the fiscal month)
            // then we need to get "previous" year results
            if (date.month.number <= startMonth)
                calendar = calendar.minus(1, DateTimeUnit.YEAR)
        }
        yearStart = calendar.atTime(0, 0)
        calendar = calendar.plus(1, DateTimeUnit.YEAR)
        yearEnd = calendar.atTime(0, 0)
    }

    init {
        calculateDates(locale, date, startMonth)
    }
}
