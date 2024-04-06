package ru.alexeystarchikov.moneywallet.calendar.domain

import androidx.compose.runtime.Immutable
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionUiModel

@Immutable
data class TransactionsCollection(
    val scheduleItems: List<ScheduleUiModel> = emptyList(),
    val items: List<TransactionUiModel.DataUiModel> = emptyList()
)
