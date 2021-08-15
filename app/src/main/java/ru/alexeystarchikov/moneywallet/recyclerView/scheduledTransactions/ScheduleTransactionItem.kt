package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails

open class ScheduleTransactionItem(var transaction: ScheduledTransactionDetails) :
    ScheduleItem(false) {
}
