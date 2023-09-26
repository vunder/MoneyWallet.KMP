package ru.alexeystarchikov.moneywallet.calendar

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val currentMonth: YearMonth = YearMonth.now(),
    val currentDate: LocalDate = LocalDate.now(),
    val scheduledTransactions: List<ScheduledTransactionDetails> = emptyList(),
    val transactions: List<Transaction> = emptyList()
)
