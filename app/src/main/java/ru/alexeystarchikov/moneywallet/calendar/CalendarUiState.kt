package ru.alexeystarchikov.moneywallet.calendar

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val currentDate: LocalDate = LocalDate.now(),
    val hasCurrentDate: Boolean = false,
    val scheduledTransactions: List<ScheduleDetails> = emptyList(),
    val transactions: List<TransactionDetails> = emptyList(),
    val currentMonth: YearMonth? = null
)
