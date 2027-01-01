package ru.alexeystarchikov.moneywallet.calendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import ru.alexeystarchikov.moneywallet.calendar.domain.CalendarFilter

sealed interface CalendarEvent {
    data class SelectDay(val value: LocalDate) : CalendarEvent

    /** Selects the 1st day of the month, or today in the current one; the month that is already shown keeps its day */
    data class SelectMonth(val value: YearMonth) : CalendarEvent
    data object SelectToday : CalendarEvent
    data class ApplyFilter(val value: CalendarFilter) : CalendarEvent

    /** The app may be resumed on another day */
    data object Refresh : CalendarEvent
}
