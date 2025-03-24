package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.currentPlatform

class DashboardHelper(locale: String, date: LocalDateTime, startMonth: Int) {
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

    constructor(startMonth: Int) : this(
        currentPlatform.language,
        currentLocalDateTime(),
        startMonth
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
        calendar = LocalDate(date.year, date.monthNumber, 1)
        monthStart = calendar.atTime(0, 0)
        calendar = LocalDate(calendar.year, calendar.monthNumber, calendar.daysInMonth())
        calendar = calendar.plus(1, DateTimeUnit.DAY)
        monthEnd = calendar.atTime(0, 0)

        //year
        calendar = LocalDate(date.year, startMonth + 1, 1)
        if (startMonth > 0) {
            // If current date is ahead of the start month (current month is after the fiscal month)
            // then we need to get "previous" year results
            if (date.monthNumber <= startMonth)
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
