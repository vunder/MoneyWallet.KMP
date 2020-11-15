package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.eventbus.EventQueue.TRANSACTION_NOTIFICATION_EVENT
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.HistoryScheduledTransactionFactory.fromScheduledSplit
import ru.alexeystarchikov.moneywallet.services.HistoryScheduledTransactionFactory.fromScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TransactionFactory.fromScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.util.*

fun ScheduledTransaction.execute(context: Context, database: MoneyWalletDatabase): Int {
    return this.execute(context, database, false, null)
}

fun ScheduledTransaction.execute(context: Context, database: MoneyWalletDatabase, sync: Boolean = false, eventBus: EventBus? = null): Int {
    val scheduledSplits: List<ScheduledSplit?> = database.scheduledTransactionDao.getSplits(this.id)
    val otherTransaction = if (this.otherTransactionId != null) database.scheduledTransactionDao[this.otherTransactionId!!] else null
    val id = doExecuteScheduledTransaction(context, database, this, otherTransaction, sync, eventBus)
    //Updating history
    this.updateHistory(database, otherTransaction, scheduledSplits, ScheduleEditHistory.Execute)
    if (this.isNothingToExecute()) {
        this.updateHistory(database, otherTransaction, scheduledSplits, ScheduleEditHistory.NothingToExecute)
    }
    return id
}

fun ScheduledTransaction.updateHistory(database: MoneyWalletDatabase,
                                       otherModel: ScheduledTransaction?,
                                       scheduledSplits: List<ScheduledSplit?>,
                                       editMode: ScheduleEditHistory?) {
    val dao = database.historyScheduledTransactionDao
    val historyScheduledTransaction = fromScheduledTransaction(this, editMode)
    if (historyScheduledTransaction != null) {
        historyScheduledTransaction.id = dao.add(historyScheduledTransaction).toInt()
        if (otherModel != null) {
            val otherHistoryScheduledTransaction = fromScheduledTransaction(otherModel, editMode)
            if (otherHistoryScheduledTransaction != null) {
                otherHistoryScheduledTransaction.type = ScheduleType.None
                otherHistoryScheduledTransaction.otherId = historyScheduledTransaction.id
                otherHistoryScheduledTransaction.id = dao.add(otherHistoryScheduledTransaction).toInt()
                historyScheduledTransaction.otherId = otherHistoryScheduledTransaction.id
                dao.update(historyScheduledTransaction)
            }
        } else {
            for (scheduledSplit in scheduledSplits) {
                val historyScheduledSplit = fromScheduledSplit(scheduledSplit!!)
                historyScheduledSplit.parentId = historyScheduledTransaction.id
                dao.add(historyScheduledSplit)
            }
        }
    }
}

fun ScheduledTransaction.skip(database: MoneyWalletDatabase, otherModel: ScheduledTransaction?) {
    this.payedCount = this.payedCount + 1
    if (otherModel != null) {
        otherModel.payedCount = this.payedCount
    }
    if (this.isNothingToExecute()) {
        //Nothing to execute more - delete schedule
        this.delete(database, otherModel)
    } else {
        //Setting new execution date
        val historyItem = database.historyScheduledTransactionDao
                .getLastHistory(this.id)
        this.nextPayDate = if (historyItem != null) {
            this.getNextPayDate(historyItem.nextPayDate)
        } else {
            this.getNextPayDate()
        }
        database.scheduledTransactionDao.update(this)
        if (otherModel != null) {
            otherModel.nextPayDate = this.nextPayDate
            database.scheduledTransactionDao.update(otherModel)
        }
    }
}

fun ScheduledTransaction.delete(database: MoneyWalletDatabase, otherModel: ScheduledTransaction?) {
    val dao = database.scheduledTransactionDao
    dao.removeSplits(this.id)
    if (otherModel != null) {
        dao.remove(otherModel)
    }
    dao.remove(this)
}

private fun doExecuteScheduledTransaction(context: Context, database: MoneyWalletDatabase,
                                          model: ScheduledTransaction,
                                          otherModel: ScheduledTransaction?,
                                          sync: Boolean,
                                          eventBus: EventBus?): Int {
    //Adding new transaction
    val account = database.accountDao[model.accountId]
    if (account!!.balance == null) {
        account.balance = database.accountDao.getBalance(account.id)
        database.accountDao.update(account)
    }
    val otherAccount = if (otherModel != null) database.accountDao[otherModel.accountId] else null
    if (otherAccount != null && otherAccount.balance == null) {
        otherAccount.balance = database.accountDao.getBalance(otherAccount.id)
        database.accountDao.update(otherAccount)
    }
    account.balance = account.balance!!.add(model.amount)
    database.accountDao.update(account)
    if (otherAccount != null) {
        otherAccount.balance = otherAccount.balance!!.add(model.amount.negate())
        database.accountDao.update(otherAccount)
    }
    val transaction = fromScheduledTransaction(model, database, context)
    transaction.id = database.transactionDao.add(transaction).toInt()
    if (otherModel != null) {
        val otherTransaction = fromScheduledTransaction(otherModel, database, context)
        otherTransaction.otherTransactionId = transaction.id
        otherTransaction.id = database.transactionDao.add(otherTransaction).toInt()
        transaction.otherTransactionId = otherTransaction.id
        database.transactionDao.update(transaction)
    }
    if (sync) {
        val transactionNotification = toNotification(database, transaction)
        eventBus!!.publish(TRANSACTION_NOTIFICATION_EVENT, TransactionNotificationPair(null, transactionNotification))
    }

    //Skipping schedule
    model.skip(database, otherModel)

    return transaction.id
}

fun ScheduledTransaction.getNextPayDate(locale: Locale): Date {
    return this.type.getNextPayDate(
            this.date,
            this.nextPayDate,
            this.payedCount,
            this.repeatPeriod,
            this.isBusinessDaysOnly,
            locale
    )
}

fun ScheduledTransaction.getNextPayDate(): Date {
    return this.getNextPayDate(Locale.getDefault())
}

fun ScheduledTransaction.getNextPayDate(lastPayedDate: Date, locale: Locale): Date {
    return this.type.getNextPayDate(
            this.date,
            lastPayedDate,
            this.payedCount,
            this.repeatPeriod,
            this.isBusinessDaysOnly,
            locale
    )
}

fun ScheduledTransaction.getNextPayDate(lastPayedDate: Date): Date {
    return this.getNextPayDate(lastPayedDate, Locale.getDefault())
}

fun ScheduledTransaction.isNothingToExecute(): Boolean {
    return this.type === ScheduleType.Once ||
            this.repeatCount != null && this.payedCount >= this.repeatCount!!
}
