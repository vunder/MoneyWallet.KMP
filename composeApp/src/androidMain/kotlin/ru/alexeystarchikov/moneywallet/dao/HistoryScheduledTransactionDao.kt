package ru.alexeystarchikov.moneywallet.dao

import androidx.paging.DataSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Update
import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Dao
abstract class HistoryScheduledTransactionDao {
    fun add(transaction: HistoryScheduledTransaction) {
        transaction.id = Uuid.new()
        addTransaction(transaction)
    }

    fun add(split: HistoryScheduledSplit) {
        split.id = Uuid.new()
        addSplit(split)
    }

    @Insert
    protected abstract fun addTransaction(transaction: HistoryScheduledTransaction)

    @Insert
    protected abstract fun addSplit(split: HistoryScheduledSplit)

    @Update
    abstract fun update(transaction: HistoryScheduledTransaction)

    @Query("SELECT EXISTS(SELECT HistoryScheduleID FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId)")
    abstract fun hasHistory(scheduledTransactionId: Uuid): Boolean

    fun getHistory(scheduledTransactionId: Uuid): DataSource.Factory<Int, ScheduleHistoryDetails> {
        val sql = """
SELECT
    hst.*,
    EXISTS(SELECT 1 FROM HistoryScheduledSplit WHERE ParentTransactionHistoryScheduleID=hst.HistoryScheduleID) as HasSplits,
    Account.CurrencyCurrencyID AS AccountCurrencyID
FROM HistoryScheduledTransaction hst
JOIN Account ON Account.AccountID=hst.AccountAccountID
LEFT JOIN HistoryScheduledTransaction ohst ON ohst.HistoryScheduleID=hst.OtherTransactionHistoryScheduleID
LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ohst.AccountAccountID
WHERE
  hst.ParentScheduledTransactionID=?
  AND hst.Type>0
ORDER BY ProcessingDate DESC
"""
        val query = SimpleSQLiteQuery(sql, arrayOf(scheduledTransactionId.asString()))
        return getHistory(query)
    }

    @RawQuery(observedEntities = [ScheduleHistoryDetails::class])
    abstract fun getHistory(query: SupportSQLiteQuery): DataSource.Factory<Int, ScheduleHistoryDetails>

    //4 - ScheduleEditHistory.Postpone
    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId AND EditMode<>4 ORDER BY ProcessingDate DESC LIMIT 1")
    abstract fun getLastHistory(scheduledTransactionId: Uuid): Flow<HistoryScheduledTransaction?>

    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId AND EditMode<>4 ORDER BY ProcessingDate DESC LIMIT 1")
    abstract fun getLastHistoryBlocking(scheduledTransactionId: Uuid): HistoryScheduledTransaction?

    @Query("SELECT ExecutedTransactionId FROM HistoryScheduledTransaction WHERE HistoryScheduleID=:id LIMIT 1")
    abstract fun getTransactionId(id: String): Uuid?
}
