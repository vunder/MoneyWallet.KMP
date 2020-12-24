package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction

@Dao
interface HistoryScheduledTransactionDao {
    @Insert
    fun add(transaction: HistoryScheduledTransaction): Long

    @Insert
    fun add(split: HistoryScheduledSplit): Long

    @Update
    fun update(transaction: HistoryScheduledTransaction)

    @Query("SELECT EXISTS(SELECT HistoryScheduleID FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId)")
    fun hasHistory(scheduledTransactionId: Int): Boolean

    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId")
    fun getHistory(scheduledTransactionId: Int): List<HistoryScheduledTransaction>

    @Query("SELECT * FROM HistoryScheduledSplit WHERE ParentTransactionHistoryScheduleID=:historyScheduledTransactionId")
    fun getHistorySplits(historyScheduledTransactionId: Int): List<HistoryScheduledSplit>

    //4 - ScheduleEditHistory.Postpone
    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId AND EditMode<>4 ORDER BY HistoryScheduleID DESC LIMIT 1")
    fun getLastHistory(scheduledTransactionId: Int): HistoryScheduledTransaction?
}
