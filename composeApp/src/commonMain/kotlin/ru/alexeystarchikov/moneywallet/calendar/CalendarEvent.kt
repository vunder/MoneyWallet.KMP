package ru.alexeystarchikov.moneywallet.calendar

import kotlinx.datetime.LocalDate

sealed class CalendarEvent {
    data class SelectDay(val value: LocalDate) : CalendarEvent()
    data class MonthScroll(val value: LocalDate) : CalendarEvent()
}
