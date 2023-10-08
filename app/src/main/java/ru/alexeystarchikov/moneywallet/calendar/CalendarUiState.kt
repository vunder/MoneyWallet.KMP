package ru.alexeystarchikov.moneywallet.calendar

import ru.alexeystarchikov.moneywallet.calendar.domain.ScheduledTransactionsCollection
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val currentDate: LocalDate = LocalDate.now(),
    val hasCurrentDate: Boolean = false,
    val scheduledTransactions: ScheduledTransactionsCollection =
        ScheduledTransactionsCollection(emptyList()),
    val transactions: TransactionsCollection = TransactionsCollection(emptyList()),
    val currentMonth: YearMonth? = null
)
