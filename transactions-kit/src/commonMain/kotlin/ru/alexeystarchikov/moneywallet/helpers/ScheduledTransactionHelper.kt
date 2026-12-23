package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.HistoryScheduledTransactionDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.MemoProcessor
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.ScheduleEditHistory
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.services.HistoryScheduledTransactionFactory
import ru.alexeystarchikov.moneywallet.services.TransactionFactory
import ru.alexeystarchikov.moneywallet.services.notifications.ModelFactory.toNotification
import ru.alexeystarchikov.moneywallet.services.notifications.models.TransactionNotificationPair
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

suspend fun ScheduledTransaction.execute(
    database: IMoneyWalletDatabase,
    memoProcessor: MemoProcessor
): Uuid {
    return this.execute(database, memoProcessor, false)
}

suspend fun ScheduledTransaction.execute(
    database: IMoneyWalletDatabase,
    memoProcessor: MemoProcessor,
    sync: Boolean = false,
    automatically: Boolean = false,
    mutator: (Transaction) -> Unit = {}
): Uuid {
    // One DB transaction: a worker killed mid-way must not leave a booked payment with an un-advanced schedule.
    lateinit var id: Uuid
    database.runInTransaction { id = executeUnsafe(database, memoProcessor, sync, automatically, mutator) }
    return id
}

private suspend fun ScheduledTransaction.executeUnsafe(
    database: IMoneyWalletDatabase,
    memoProcessor: MemoProcessor,
    sync: Boolean,
    automatically: Boolean,
    mutator: (Transaction) -> Unit
): Uuid {
    val scheduledSplits: List<ScheduledSplit> = database.scheduledTransactionDao.getSplits(this.id)
    val scheduledTags = database.tagDao.getScheduledTags(this.id)
    val otherTransaction =
        if (this.otherTransactionId != null) database.scheduledTransactionDao.get(this.otherTransactionId!!) else null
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

suspend fun ScheduledTransaction.updateHistory(
    database: IMoneyWalletDatabase,
    otherModel: ScheduledTransaction?,
    scheduledSplits: List<ScheduledSplit?>,
    scheduledTags: List<String>,
    editMode: ScheduleEditHistory,
    increaseTime: Boolean,
    executed: Transaction? = null,
    otherExecuted: Transaction? = null
) {
    val dao = database.historyScheduledTransactionDao
    val historyScheduledTransaction =
        HistoryScheduledTransactionFactory.fromScheduledTransaction(
            this,
            editMode,
            increaseTime,
            executed?.id
        )
    if (historyScheduledTransaction != null) {
        if (executed != null)
            historyScheduledTransaction.memo = executed.memo
        dao.add(historyScheduledTransaction.apply {
            id = Uuid.new()
            keepAfterLastHistory(dao)
        })
        scheduledTags.forEach { tag ->
            database.tagDao.addHistoryScheduledTransactionTag(
                Uuid.new(),
                historyScheduledTransaction.id,
                tag
            )
        }
        if (otherModel != null) {
            val otherHistoryScheduledTransaction =
                HistoryScheduledTransactionFactory.fromScheduledTransaction(
                    otherModel,
                    editMode,
                    increaseTime,
                    otherExecuted?.id
                )
            if (otherHistoryScheduledTransaction != null) {
                if (otherExecuted != null)
                    otherHistoryScheduledTransaction.memo = otherExecuted.memo
                otherHistoryScheduledTransaction.type = ScheduleType.None
                otherHistoryScheduledTransaction.otherId = historyScheduledTransaction.id
                dao.add(otherHistoryScheduledTransaction.apply {
                    this.id = Uuid.new()
                    keepAfterLastHistory(dao)
                })
                historyScheduledTransaction.otherId = otherHistoryScheduledTransaction.id
                dao.update(historyScheduledTransaction)
                scheduledTags.forEach { tag ->
                    database.tagDao.addHistoryScheduledTransactionTag(
                        Uuid.new(),
                        otherHistoryScheduledTransaction.id,
                        tag
                    )
                }
            }
        } else {
            for (scheduledSplit in scheduledSplits) {
                val historyScheduledSplit =
                    HistoryScheduledTransactionFactory.fromScheduledSplit(scheduledSplit!!)
                historyScheduledSplit.parentId = historyScheduledTransaction.id
                dao.add(historyScheduledSplit.apply { id = Uuid.new() })
            }
        }
    }
}

/**
 * History is ordered by local time. If the device clock moved back since the last record, continues one second after it
 * (the stored precision), so the newest record stays last. UTC is used only for the arithmetic: it has no DST shifts.
 */
private suspend fun HistoryScheduledTransaction.keepAfterLastHistory(dao: HistoryScheduledTransactionDao) {
    val last = dao.getLastProcessingDate(parentId) ?: return
    val current = processingDate ?: return
    if (current < last)
        processingDate = last.toInstant(TimeZone.UTC).plus(1.seconds).toLocalDateTime(TimeZone.UTC)
}

suspend fun ScheduledTransaction.skip(
    database: IMoneyWalletDatabase,
    otherModel: ScheduledTransaction?
) {
    this.payedCount += 1
    if (otherModel != null) {
        otherModel.payedCount = this.payedCount
    }
    if (this.isNothingToExecute()) {
        //Nothing to execute more - delete schedule
        this.delete(database, otherModel)
    } else {
        //Setting new execution date
        val historyItem =
            database.historyScheduledTransactionDao.getLastHistory(this.id).firstOrNull()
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

suspend fun ScheduledTransaction.delete(
    database: IMoneyWalletDatabase,
    otherModel: ScheduledTransaction?
) {
    val dao = database.scheduledTransactionDao
    dao.removeSplits(this.id)
    if (otherModel != null) {
        dao.remove(otherModel)
    }
    dao.remove(this)
}

private suspend fun doExecuteScheduledTransaction(
    database: IMoneyWalletDatabase,
    memoProcessor: MemoProcessor,
    model: ScheduledTransaction,
    scheduledSplits: List<ScheduledSplit>,
    scheduledTags: List<String>,
    otherModel: ScheduledTransaction?,
    sync: Boolean,
    mutator: (Transaction) -> Unit = {}
): Pair<Transaction, Transaction?> {
    //Adding new transaction
    val transaction = TransactionFactory.fromScheduledTransaction(model, database, memoProcessor)
    mutator(transaction)
    transaction.id = Uuid.new()
    database.transactionDao.add(transaction)
    database.accountDao.updateAccountBalance(model.accountId)
    scheduledTags.forEach { tag ->
        database.tagDao.addTransactionTag(
            Uuid.new(),
            transaction.id,
            tag
        )
    }
    var otherTransaction: Transaction? = null
    if (otherModel != null) {
        otherTransaction =
            TransactionFactory.fromScheduledTransaction(otherModel, database, memoProcessor)
        otherTransaction.id = Uuid.new()
        otherTransaction.otherTransactionId = transaction.id
        database.transactionDao.add(otherTransaction)
        transaction.otherTransactionId = otherTransaction.id
        database.transactionDao.update(transaction)
        scheduledTags.forEach { tag ->
            database.tagDao.addTransactionTag(
                Uuid.new(),
                otherTransaction.id,
                tag
            )
        }
        database.accountDao.updateAccountBalance(otherModel.accountId)
    } else {
        scheduledSplits.forEach {
            val split = Split(
                id = Uuid.new(),
                categoryId = it.categoryId,
                projectId = it.projectId,
                amount = it.amount,
                memo = memoProcessor.processTemplates(it.memo, transaction.date),
                transactionId = transaction.id
            )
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

fun ScheduledTransaction.getNextPayDate(locale: String, now: LocalDateTime = currentLocalDateTime()): LocalDateTime {
    return this.type.getNextPayDate(
        this.date,
        this.nextPayDate,
        this.payedCount,
        this.repeatPeriod,
        this.isBusinessDaysOnly,
        locale,
        now
    )
}

fun ScheduledTransaction.getNextPayDate(): LocalDateTime {
    return this.getNextPayDate("")
}

fun ScheduledTransaction.getNextPayDate(
    lastPayedDate: LocalDateTime,
    locale: String,
    now: LocalDateTime = currentLocalDateTime()
): LocalDateTime {
    return this.type.getNextPayDate(
        this.date,
        lastPayedDate,
        this.payedCount,
        this.repeatPeriod,
        this.isBusinessDaysOnly,
        locale,
        now
    )
}

/**
 * Dates of a repeating schedule's occurrences from [ScheduledTransaction.nextPayDate] up to [until] (exclusive).
 * Pure: works on a copy. Honours repeat count / paid count, business-days-only and [locale].
 * [lastScheduledDate]: next pay date stored in the last history record, postpones excluded. History is written after the
 * schedule advances, so it normally equals [ScheduledTransaction.nextPayDate] unless that was postponed; drives the step after the
 * first occurrence.
 * [now]: injectable clock for the next-date calculation. Stops if the next date stops moving.
 */
fun ScheduledTransaction.occurrences(
    until: LocalDateTime,
    lastScheduledDate: LocalDateTime? = null,
    locale: String = "",
    now: LocalDateTime = currentLocalDateTime()
): List<LocalDateTime> {
    val item = copy()
    val result = mutableListOf<LocalDateTime>()
    var first = true
    var previous: LocalDateTime? = null
    while (item.nextPayDate < until && (item.repeatCount == null || item.payedCount < item.repeatCount!!)) {
        result.add(item.nextPayDate)
        item.payedCount++
        if (first) {
            item.nextPayDate = lastScheduledDate?.let { item.getNextPayDate(it, locale, now) } ?: item.getNextPayDate(locale, now)
            first = false
        } else {
            item.nextPayDate = item.getNextPayDate(locale, now)
            if (previous == item.nextPayDate) break
            previous = item.nextPayDate
        }
    }
    return result
}

fun ScheduledTransaction.getNextPayDate(lastPayedDate: LocalDateTime): LocalDateTime {
    return this.getNextPayDate(lastPayedDate, "")
}

/** True when executing the next occurrence finishes a series limited by [ScheduledTransaction.repeatCount]. */
fun ScheduledTransaction.isLastOccurrence(): Boolean = isLastOccurrence(type, repeatCount, payedCount)

/** Occurrences left in a series limited by [ScheduledTransaction.repeatCount]; null for endless or one-time schedules. */
fun ScheduledTransaction.remainingOccurrences(): Int? =
    if (repeatCount != null && type.isRepeatable()) (repeatCount!! - payedCount).coerceAtLeast(0) else null

fun skipEndsSeries(remainingOccurrences: Int?, skipCount: Int): Boolean =
    remainingOccurrences != null && remainingOccurrences in 1..skipCount

fun isLastOccurrence(type: ScheduleType, repeatCount: Int?, payedCount: Int): Boolean =
    repeatCount != null && type.isRepeatable() && payedCount == repeatCount - 1

fun ScheduledTransaction.isNothingToExecute(): Boolean {
    return this.type === ScheduleType.Once ||
            this.repeatCount != null && this.payedCount >= this.repeatCount!!
}
