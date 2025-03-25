package ru.alexeystarchikov.moneywallet.reports.models

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.helpers.atEndOfDay
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.daysInMonth

enum class ReportDateRange {
    Months1, PrevMonth, Months3, HalfYear, Year, Custom, AllTheTime;

    fun getDates(dates: Array<LocalDateTime>) {
        getDates(currentLocalDateTime(), dates)
    }

    fun getDates(atDate: LocalDateTime, dates: Array<LocalDateTime>) {
        var date = atDate.date.plus(1, DateTimeUnit.DAY).atEndOfDay()
        when {
            this == Months1 -> {
                dates[1] = LocalDate(date.year, date.month, date.daysInMonth()).atTime(date.time)
            }

            this == PrevMonth -> {
                date = date.date.minus(1, DateTimeUnit.MONTH).atTime(date.time)
                dates[1] = LocalDate(date.year, date.month, date.daysInMonth()).atTime(date.time)
            }

            this == Months3 -> {
                dates[1] = LocalDate(date.year, date.month, date.daysInMonth()).atTime(date.time)
                date = date.date.minus(2, DateTimeUnit.MONTH).atTime(date.time)
            }

            this == HalfYear -> {
                dates[1] = LocalDate(date.year, date.month, date.daysInMonth()).atTime(date.time)
                date = date.date.minus(5, DateTimeUnit.MONTH).atTime(date.time)
            }

            this == Year -> {
                dates[1] = LocalDate(date.year, date.month, date.daysInMonth()).atTime(date.time)
                date = date.date.minus(11, DateTimeUnit.MONTH).atTime(date.time)
            }
        }
        dates[0] = LocalDate(date.year, date.monthNumber, 1).atTime(0, 0)
    }
}
