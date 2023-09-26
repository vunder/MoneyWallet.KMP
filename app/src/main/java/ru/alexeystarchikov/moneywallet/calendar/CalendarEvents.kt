package ru.alexeystarchikov.moneywallet.calendar

import java.time.LocalDate
import java.time.YearMonth

sealed class CalendarEvents {
    data class SelectDay(val value: LocalDate) : CalendarEvents()
    data object SelectPrevMonth : CalendarEvents()
    data object SelectNextMonth : CalendarEvents()
//    data class SelectMonthYear(val value: YearMonth): CalendarEvents()
}
