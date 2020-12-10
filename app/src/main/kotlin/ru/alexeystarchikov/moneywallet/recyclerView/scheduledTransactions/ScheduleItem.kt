package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction

open class ScheduleItem {
    var transaction: ScheduledTransaction? = null
    var isHeader = false
}
