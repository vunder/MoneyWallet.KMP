package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

import androidx.compose.runtime.Stable

@Stable
data class HistoryRowModel(
    val current: HistoryItemModel,
    val previous: HistoryItemModel?
)
