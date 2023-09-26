package ru.alexeystarchikov.moneywallet.calendar

import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val currentMonth: YearMonth,
    val currentDate: LocalDate
)
