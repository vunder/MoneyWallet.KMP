package ru.alexeystarchikov.moneywallet.calendar

import java.time.LocalDate

sealed class CalendarEvent {
    data class SelectDay(val value: LocalDate) : CalendarEvent()
//    data object SelectPrevMonth : CalendarEvent()
//    data object SelectNextMonth : CalendarEvent()
//    data class SelectMonthYear(val value: YearMonth): CalendarEvents()
}
