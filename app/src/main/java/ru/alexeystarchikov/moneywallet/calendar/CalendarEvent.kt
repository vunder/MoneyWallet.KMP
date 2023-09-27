package ru.alexeystarchikov.moneywallet.calendar

import java.time.LocalDate
import java.time.YearMonth

sealed class CalendarEvent {
    data class SelectDay(val value: LocalDate) : CalendarEvent()
    data class MonthScroll(val value: YearMonth) : CalendarEvent()
//    data object SelectPrevMonth : CalendarEvent()
//    data object SelectNextMonth : CalendarEvent()
//    data class SelectMonthYear(val value: YearMonth): CalendarEvents()
}
