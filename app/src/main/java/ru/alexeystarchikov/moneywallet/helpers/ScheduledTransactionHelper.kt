package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.models.*
import ru.alexeystarchikov.moneywallet.services.HistoryScheduledTransactionFactory.fromScheduledSplit
import ru.alexeystarchikov.moneywallet.services.HistoryScheduledTransactionFactory.fromScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.TransactionFactory.fromScheduledTransaction
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import java.util.*

fun ScheduledTransaction.execute(context: Context, database: MoneyWalletDatabase): UUID {
    return this.execute(context, database, false)
}

fun ScheduledTransaction.execute(
    context: Context,
    database: MoneyWalletDatabase,
    sync: Boolean = false
): UUID {
    val scheduledSplits: List<ScheduledSplit> = database.scheduledTransactionDao.getSplits(this.id)
    val otherTransaction =
        if (this.otherTransactionId != null) database.scheduledTransactionDao[this.otherTransactionId!!] else null
    val id = doExecuteScheduledTransaction(
        context,
        database,
        this,
        scheduledSplits,
        otherTransaction,
        sync
    )
    //Updating history
    this.updateHistory(database, otherTransaction, scheduledSplits, ScheduleEditHistory.Execute)
    if (this.isNothingToExecute()) {
        this.updateHistory(
            database,
            otherTransaction,
            scheduledSplits,
            ScheduleEditHistory.NothingToExecute
        )
    }
    return id
}

fun ScheduledTransaction.updateHistory(
    database: MoneyWalletDatabase,
    otherModel: ScheduledTransaction?,
    scheduledSplits: List<ScheduledSplit?>,
    editMode: ScheduleEditHistory?
) {
    val dao = database.historyScheduledTransactionDao
    val historyScheduledTransaction = fromScheduledTransaction(this, editMode)
    if (historyScheduledTransaction != null) {
        dao.add(historyScheduledTransaction)
        if (otherModel != null) {
            val otherHistoryScheduledTransaction = fromScheduledTransaction(otherModel, editMode)
            if (otherHistoryScheduledTransaction != null) {
                otherHistoryScheduledTransaction.type = ScheduleType.None
                otherHistoryScheduledTransaction.otherId = historyScheduledTransaction.id
                dao.add(otherHistoryScheduledTransaction)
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

private fun doExecuteScheduledTransaction(
    context: Context,
    database: MoneyWalletDatabase,
    model: ScheduledTransaction,
    scheduledSplits: List<ScheduledSplit>,
    otherModel: ScheduledTransaction?,
    sync: Boolean
): UUID {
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
    database.transactionDao.add(transaction)
    if (otherModel != null) {
        val otherTransaction = fromScheduledTransaction(otherModel, database, context)
        otherTransaction.otherTransactionId = transaction.id
        database.transactionDao.add(otherTransaction)
        transaction.otherTransactionId = otherTransaction.id
        database.transactionDao.update(transaction)
    } else {
        scheduledSplits.forEach {
            val split = Split().apply {
                categoryId = it.categoryId
                projectId = it.projectId
                amount = it.amount
                memo = MemoTemplatesHelper.processTemplates(context, it.memo, transaction.date)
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

fun MoneyWalletDatabase.liveScheduleDetails(): Flow<List<ScheduledTransactionDetails>> =
    combine(
        scheduledTransactionDao.liveScheduleDetails(),
        scheduledTransactionDao.liveScheduleTransferDetails(),
        currencyDao.observeAll(),
        currencyRateDao.latestRates()
    ) { details, otherDetails, currencies, rates ->
        details.filter { it.otherTransaction != null }
            .forEach { item ->
                otherDetails.firstOrNull { o -> o.transaction.otherTransactionId == item.transaction.id }
                    ?.let { otherItem ->
                        item.otherAccount = otherItem.account
                        item.otherReceiver = otherItem.receiver
                        item.otherCategory = otherItem.category
                        item.otherProject = otherItem.project
                    }
            }
        val mainCurrency = currencies.first { it.isMain }
        details.forEach { item ->
            item.currency =
                currencies.firstOrNull { it.id == item.account?.currencyId }
                    ?: mainCurrency
            item.rate =
                rates.firstOrNull { rate -> rate.parentCurrencyId == item.currency?.id }?.rate
                    ?: 1.0
        }

        details
    }
        .onEach {
            query(
                "SELECT ScheduleID, EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=ScheduleID) FROM ScheduledTransaction WHERE Type<>0",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getUUID(0)
                    it.firstOrNull { item -> item.transaction.id == id }?.hasSplits =
                        cursor.getInt(1) > 0
                }
            }
        }
