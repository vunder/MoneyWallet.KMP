package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction

internal class ScheduledTransferItem(transaction: ScheduledTransaction?, val otherTransaction: ScheduledTransaction) : ScheduleItem() {
    init {
        this.transaction = transaction
    }
}
