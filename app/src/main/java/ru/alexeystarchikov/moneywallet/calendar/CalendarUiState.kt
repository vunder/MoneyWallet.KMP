package ru.alexeystarchikov.moneywallet.calendar

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val currentDate: LocalDate = LocalDate.now(),
    val hasCurrentDate: Boolean = false,
    val scheduledTransactions: ImmutableList<ScheduleDetails> = persistentListOf(),
    val transactions: ImmutableList<TransactionDetails> = persistentListOf(),
    val currentMonth: YearMonth? = null
)
