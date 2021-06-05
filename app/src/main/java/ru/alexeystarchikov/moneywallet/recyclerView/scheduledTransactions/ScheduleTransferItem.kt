package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction

class ScheduleTransferItem(transaction: ScheduledTransaction, val otherTransaction: ScheduledTransaction) : ScheduleTransactionItem(transaction)
