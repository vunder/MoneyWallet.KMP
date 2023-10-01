package ru.alexeystarchikov.moneywallet.calendar

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val currentDate: LocalDate = LocalDate.now(),
    val scheduledTransactions: List<ScheduledTransactionDetails> = emptyList(),
    val transactions: List<TransactionDetails> = emptyList(),
    val currentMonth: YearMonth = YearMonth.now()
)
