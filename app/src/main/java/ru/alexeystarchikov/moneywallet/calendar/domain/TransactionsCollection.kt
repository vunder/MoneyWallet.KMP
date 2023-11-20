package ru.alexeystarchikov.moneywallet.calendar.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel

@Immutable
data class TransactionsCollection(
    val scheduleItems: List<ScheduleDetails> = emptyList(),
    val items: List<TransactionUiModel> = emptyList()
)
