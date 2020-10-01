package ru.alexeystarchikov.moneywallet.RecyclerView.ScheduledTransactions

import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction

internal class ScheduledTransferItem(transaction: ScheduledTransaction?, otherTransaction: ScheduledTransaction) : ScheduleItem() {
    var OtherTransaction: ScheduledTransaction

    init {
        Transaction = transaction
        OtherTransaction = otherTransaction
    }
}