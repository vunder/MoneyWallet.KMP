package ru.alexeystarchikov.moneywallet.calendar

import java.time.LocalDate
import java.time.YearMonth

sealed class CalendarEvent {
    data class SelectDay(val value: LocalDate) : CalendarEvent()
    data class MonthScroll(val value: YearMonth, val preserveDecimals: Boolean) : CalendarEvent()
    data object Refresh : CalendarEvent()
}
