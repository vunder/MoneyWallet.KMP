package ru.alexeystarchikov.moneywallet.calendar

import ru.alexeystarchikov.moneywallet.calendar.domain.ScheduledTransactionsCollection
import ru.alexeystarchikov.moneywallet.calendar.domain.TransactionsCollection

data class CalendarUiState(
    val scheduledTransactions: ScheduledTransactionsCollection =
        ScheduledTransactionsCollection(emptyList()),
    val transactions: TransactionsCollection = TransactionsCollection(emptyList()),
)
