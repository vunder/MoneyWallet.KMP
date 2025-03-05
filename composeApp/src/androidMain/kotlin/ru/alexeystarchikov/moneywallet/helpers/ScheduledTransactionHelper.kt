@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.HistoryScheduledTransactionFactory.fromScheduledSplit
import ru.alexeystarchikov.moneywallet.services.HistoryScheduledTransactionFactory.fromScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TransactionFactory.fromScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.util.Locale
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

fun ScheduledTransaction.execute(
    database: MoneyWalletDatabase,
    memoProcessor: MemoProcessor
): Uuid {
    return this.execute(database, memoProcessor, false)
}

fun ScheduledTransaction.execute(
    database: MoneyWalletDatabase,
    memoProcessor: MemoProcessor,
    sync: Boolean = false,
    automatically: Boolean = false,
    mutator: (Transaction) -> Unit = {}
): Uuid {
    val scheduledSplits: List<ScheduledSplit> = database.scheduledTransactionDao.getSplits(this.id)
    val scheduledTags = database.tagDao.getScheduledTags(this.id)
    val otherTransaction =
        if (this.otherTransactionId != null) database.scheduledTransactionDao[this.otherTransactionId!!] else null
    val result = doExecuteScheduledTransaction(
        database,
        memoProcessor,
        this,
        scheduledSplits,
        scheduledTags,
        otherTransaction,
        sync,
        mutator
    )
    //Updating history
    this.updateHistory(
        database,
        otherTransaction,
        scheduledSplits,
        scheduledTags,
        if (automatically) ScheduleEditHistory.ExecuteAutomatically else ScheduleEditHistory.Execute,
        increaseTime = false,
        executed = result.first,
        otherExecuted = result.second
    )
    if (this.isNothingToExecute()) {
        this.updateHistory(
            database,
            otherTransaction,
            scheduledSplits,
            scheduledTags,
            if (automatically)
                ScheduleEditHistory.NothingToExecuteAutomatically
            else
                ScheduleEditHistory.NothingToExecute,
            increaseTime = true,
            executed = null,
            otherExecuted = null
        )
    }
    return result.first.id
}

fun ScheduledTransaction.updateHistory(
    database: MoneyWalletDatabase,
    otherModel: ScheduledTransaction?,
    scheduledSplits: List<ScheduledSplit?>,
    scheduledTags: List<String>,
    editMode: ScheduleEditHistory?,
    increaseTime: Boolean,
    executed: Transaction? = null,
    otherExecuted: Transaction? = null
) {
    val dao = database.historyScheduledTransactionDao
    val historyScheduledTransaction =
        fromScheduledTransaction(this, editMode, increaseTime, executed?.id)
    if (historyScheduledTransaction != null) {
        historyScheduledTransaction.memo = executed?.memo
        dao.add(historyScheduledTransaction)
        scheduledTags.forEach { tag ->
            database.tagDao.addHistoryScheduledTag(
                historyScheduledTransaction.id,
                tag
            )
        }
        if (otherModel != null) {
            val otherHistoryScheduledTransaction =
                fromScheduledTransaction(otherModel, editMode, increaseTime, otherExecuted?.id)
            if (otherHistoryScheduledTransaction != null) {
                otherHistoryScheduledTransaction.memo = otherExecuted?.memo
                otherHistoryScheduledTransaction.type = ScheduleType.None
                otherHistoryScheduledTransaction.otherId = historyScheduledTransaction.id
                dao.add(otherHistoryScheduledTransaction)
                historyScheduledTransaction.otherId = otherHistoryScheduledTransaction.id
                dao.update(historyScheduledTransaction)
                scheduledTags.forEach { tag ->
                    database.tagDao.addHistoryScheduledTag(
                        otherHistoryScheduledTransaction.id,
                        tag
                    )
                }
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
    this.payedCount += 1
    if (otherModel != null) {
        otherModel.payedCount = this.payedCount
    }
    if (this.isNothingToExecute()) {
        //Nothing to execute more - delete schedule
        this.delete(database, otherModel)
    } else {
        //Setting new execution date
        val historyItem = database.historyScheduledTransactionDao
            .getLastHistoryBlocking(this.id)
        this.nextPayDate = if (historyItem != null) {
            this.getNextPayDate(historyItem.nextPayDate)
        } else {
            this.getNextPayDate()
        }
        database.scheduledTransactionDao.updateSchedule(this.id, payedCount, nextPayDate)
        if (otherModel != null) {
            otherModel.nextPayDate = this.nextPayDate
            database.scheduledTransactionDao.updateSchedule(
                otherModel.id,
                otherModel.payedCount,
                otherModel.nextPayDate
            )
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

private fun doExecuteScheduledTransaction(
    database: MoneyWalletDatabase,
    memoProcessor: MemoProcessor,
    model: ScheduledTransaction,
    scheduledSplits: List<ScheduledSplit>,
    scheduledTags: List<String>,
    otherModel: ScheduledTransaction?,
    sync: Boolean,
    mutator: (Transaction) -> Unit = {}
): Pair<Transaction, Transaction?> {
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
    val transaction = fromScheduledTransaction(model, database, memoProcessor)
    mutator(transaction)
    database.transactionDao.add(transaction)
    scheduledTags.forEach { tag -> database.tagDao.addTag(transaction.id, tag) }
    var otherTransaction: Transaction? = null
    if (otherModel != null) {
        otherTransaction = fromScheduledTransaction(otherModel, database, memoProcessor)
        otherTransaction.otherTransactionId = transaction.id
        database.transactionDao.add(otherTransaction)
        transaction.otherTransactionId = otherTransaction.id
        database.transactionDao.update(transaction)
        scheduledTags.forEach { tag -> database.tagDao.addTag(otherTransaction.id, tag) }
    } else {
        scheduledSplits.forEach {
            val split = Split().apply {
                categoryId = it.categoryId
                projectId = it.projectId
                amount = it.amount
                memo = memoProcessor.processTemplates(it.memo, transaction.date)
                transactionId = transaction.id
            }
            database.transactionDao.add(split)
        }
    }
    if (sync) {
        val transactionNotification = toNotification(database, transaction)
        GlobalBus.post(TransactionNotificationPair(null, transactionNotification))
    }

    //Skipping schedule
    model.skip(database, otherModel)

    return Pair(transaction, otherTransaction)
}

fun ScheduledTransaction.getNextPayDate(locale: Locale): LocalDateTime {
    return this.type.getNextPayDate(
        this.date,
        this.nextPayDate,
        this.payedCount,
        this.repeatPeriod,
        this.isBusinessDaysOnly,
        locale
    )
}

fun ScheduledTransaction.getNextPayDate(): LocalDateTime {
    return this.getNextPayDate(Locale.getDefault())
}

fun ScheduledTransaction.getNextPayDate(
    lastPayedDate: LocalDateTime,
    locale: Locale
): LocalDateTime {
    return this.type.getNextPayDate(
        this.date,
        lastPayedDate,
        this.payedCount,
        this.repeatPeriod,
        this.isBusinessDaysOnly,
        locale
    )
}

fun ScheduledTransaction.getNextPayDate(lastPayedDate: LocalDateTime): LocalDateTime {
    return this.getNextPayDate(lastPayedDate, Locale.getDefault())
}

fun ScheduledTransaction.isNothingToExecute(): Boolean {
    return this.type === ScheduleType.Once ||
            this.repeatCount != null && this.payedCount >= this.repeatCount!!
}
