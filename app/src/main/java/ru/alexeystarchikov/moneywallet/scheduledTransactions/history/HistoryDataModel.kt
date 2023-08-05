package ru.alexeystarchikov.moneywallet.scheduledTransactions.history

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails

/**
 * Defines history item with "previous" item to provide difference between items
 */
data class HistoryDataModel(
    val current: ScheduleHistoryDetails,
    val previous: ScheduleHistoryDetails?
)
