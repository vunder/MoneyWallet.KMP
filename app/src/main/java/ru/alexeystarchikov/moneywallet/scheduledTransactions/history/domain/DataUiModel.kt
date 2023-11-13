package ru.alexeystarchikov.moneywallet.scheduledTransactions.history.domain

data class DataUiModel(
    val current: ScheduleUiModel,
    val previous: ScheduleUiModel?
)
