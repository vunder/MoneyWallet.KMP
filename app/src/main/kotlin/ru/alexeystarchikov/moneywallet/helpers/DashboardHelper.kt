package ru.alexeystarchikov.moneywallet.helpers

import java.util.*

class DashboardHelper(locale: Locale, date: Date) {
    var dayStart: Date? = null
        private set
    var dayEnd: Date? = null
        private set
    var weekStart: Date? = null
        private set
    var weekEnd: Date? = null
        private set
    var monthStart: Date? = null
        private set
    var monthEnd: Date? = null
        private set

    constructor() : this(Locale.getDefault(), Calendar.getInstance(Locale.getDefault()).time)

    private fun calculateDates(locale: Locale, date: Date) {
        var calendar = Calendar.getInstance(locale).apply {
            time = date
            resetTime()
        }
        dayStart = calendar.time
        calendar.add(Calendar.DATE, 1)
        dayEnd = calendar.time
        calendar = Calendar.getInstance(locale).apply {
            time = date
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
        weekStart = calendar.time
        calendar.add(Calendar.DATE, 7)
        weekEnd = calendar.time
        calendar = Calendar.getInstance(locale).apply {
            time = date
            resetTime()
            this[Calendar.DAY_OF_MONTH] = 1
        }
        monthStart = calendar.time
        calendar[Calendar.DAY_OF_MONTH] = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        calendar.add(Calendar.DATE, 1)
        monthEnd = calendar.time
    }

    init {
        calculateDates(locale, date)
    }
}
