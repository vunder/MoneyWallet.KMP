package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction

@Dao
interface ScheduledTransactionDao {
    @Insert
    fun add(scheduledTransaction: ScheduledTransaction): Long

    @Insert
    fun add(scheduledSplit: ScheduledSplit): Long

    @Update
    fun update(scheduledTransaction: ScheduledTransaction)

    @Update
    fun update(scheduledSplit: ScheduledSplit)

    @Delete
    fun remove(scheduledTransaction: ScheduledTransaction)

    @Query("DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=:scheduledTransactionId")
    fun removeSplits(scheduledTransactionId: Int)

    @Delete
    fun remove(scheduledSplit: ScheduledSplit)

    @Query("DELETE FROM ScheduledSplit WHERE SplitID=:scheduledSplitId")
    fun removeSplit(scheduledSplitId: Int)

    @get:Query("SELECT * FROM ScheduledTransaction")
    val all: List<ScheduledTransaction>

    @get:Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 ORDER BY NextPayDate")
    val schedule: List<ScheduledTransaction>

    @Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 AND date(NextPayDate)=date(:date) ORDER BY NextPayDate")
    fun getSchedule(date: String): List<ScheduledTransaction>

    @get:Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 ORDER BY NextPayDate")
    val liveSchedule: LiveData<List<ScheduledTransaction>>

    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID=:id LIMIT 1")
    operator fun get(id: Int): ScheduledTransaction?

    @Query("SELECT * FROM ScheduledTransaction WHERE OtherTransactionScheduleID=:id LIMIT 1")
    fun getOther(id: Int): ScheduledTransaction?

    @Query("SELECT EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId)")
    fun hasSplits(transactionId: Int): Boolean

    @Query("SELECT * FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId")
    fun getSplits(transactionId: Int): List<ScheduledSplit>

    @Query("SELECT * FROM ScheduledSplit WHERE SplitID=:splitId")
    fun getSplit(splitId: Int): ScheduledSplit?
}
