package ru.alexeystarchikov.moneywallet.RecyclerView.ScheduledTransactions;

import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;

class ScheduledTransferItem extends ScheduleItem {
    ScheduledTransaction OtherTransaction;

    ScheduledTransferItem(ScheduledTransaction transaction, ScheduledTransaction otherTransaction) {
        this.Transaction = transaction;
        this.OtherTransaction = otherTransaction;
    }
}
