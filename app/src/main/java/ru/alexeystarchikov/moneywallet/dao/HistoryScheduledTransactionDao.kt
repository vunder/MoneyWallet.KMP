package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction

@Dao
abstract class HistoryScheduledTransactionDao {
    fun add(transaction: HistoryScheduledTransaction): Int {
        transaction.id = lastTransactionId() + 1
        addTransaction(transaction)
        return transaction.id
    }

    fun add(split: HistoryScheduledSplit): Int {
        split.id = lastSplitId() + 1
        addSplit(split)
        return split.id
    }

    @Query("SELECT HistoryScheduleID from HistoryScheduledTransaction ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastTransactionId(): Int

    @Insert
    protected abstract fun addTransaction(transaction: HistoryScheduledTransaction)

    @Query("SELECT HistorySplitID from HistoryScheduledSplit ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastSplitId(): Int

    @Insert
    protected abstract fun addSplit(split: HistoryScheduledSplit)

    @Update
    abstract fun update(transaction: HistoryScheduledTransaction)

    @Query("SELECT EXISTS(SELECT HistoryScheduleID FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId)")
    abstract fun hasHistory(scheduledTransactionId: Int): Boolean

    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId")
    abstract fun getHistory(scheduledTransactionId: Int): List<HistoryScheduledTransaction>

    @Query("SELECT * FROM HistoryScheduledSplit WHERE ParentTransactionHistoryScheduleID=:historyScheduledTransactionId")
    abstract fun getHistorySplits(historyScheduledTransactionId: Int): List<HistoryScheduledSplit>

    //4 - ScheduleEditHistory.Postpone
    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId AND EditMode<>4 ORDER BY HistoryScheduleID DESC LIMIT 1")
    abstract fun getLastHistory(scheduledTransactionId: Int): HistoryScheduledTransaction?
}
