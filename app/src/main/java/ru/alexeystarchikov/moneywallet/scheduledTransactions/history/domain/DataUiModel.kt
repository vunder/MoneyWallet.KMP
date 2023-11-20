package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

data class DataUiModel(
    val current: HistoryItemModel,
    val previous: HistoryItemModel?
)
