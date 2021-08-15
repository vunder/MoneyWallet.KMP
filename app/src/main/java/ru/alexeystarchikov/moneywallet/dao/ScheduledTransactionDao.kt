package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction

@Dao
abstract class ScheduledTransactionDao {
    fun add(scheduledTransaction: ScheduledTransaction): Int {
        scheduledTransaction.id = lastTransactionId() + 1
        addTransaction(scheduledTransaction)
        return scheduledTransaction.id
    }

    fun add(scheduledSplit: ScheduledSplit): Int {
        scheduledSplit.id = lastSplitId() + 1
        addSplit(scheduledSplit)
        return scheduledSplit.id
    }

    @Query("SELECT ScheduleID from ScheduledTransaction ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastTransactionId(): Int

    @Insert
    protected abstract fun addTransaction(transaction: ScheduledTransaction)

    @Query("SELECT SplitID from ScheduledSplit ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastSplitId(): Int

    @Insert
    protected abstract fun addSplit(split: ScheduledSplit)

    @Update
    abstract fun update(scheduledTransaction: ScheduledTransaction)

    @Update
    abstract fun update(scheduledSplit: ScheduledSplit)

    @Delete
    abstract fun remove(scheduledTransaction: ScheduledTransaction)

    @Query("DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=:scheduledTransactionId")
    abstract fun removeSplits(scheduledTransactionId: Int)

    @Delete
    abstract fun remove(scheduledSplit: ScheduledSplit)

    @Query("DELETE FROM ScheduledSplit WHERE SplitID=:scheduledSplitId")
    abstract fun removeSplit(scheduledSplitId: Int)

    @get:Query("SELECT * FROM ScheduledTransaction")
    abstract val all: List<ScheduledTransaction>

    @get:Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 ORDER BY NextPayDate")
    abstract val schedule: List<ScheduledTransaction>

    @Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 AND date(NextPayDate)=date(:date) ORDER BY NextPayDate")
    abstract fun getSchedule(date: String): List<ScheduledTransaction>

    @Transaction
    @Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 AND date(NextPayDate)=date(:date) ORDER BY NextPayDate")
    abstract fun getScheduleFlow(date: String): Flow<List<ScheduledTransactionDetails>>

    /**
     * Returns list of actual recurrences with details
     */
    @get:Transaction
    @get:Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 ORDER BY NextPayDate")
    abstract val liveScheduleDetails: Flow<List<ScheduledTransactionDetails>>

    /**
     * Returns list of actual transfer recurrences with details
     */
    @get:Transaction
    @get:Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID IN (SELECT OtherTransactionScheduleID FROM ScheduledTransaction WHERE Type<>0 AND OtherTransactionScheduleID IS NOT NULL) ORDER BY NextPayDate")
    abstract val liveScheduleTransferDetails: Flow<List<ScheduledTransactionDetails>>

    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID=:id LIMIT 1")
    abstract operator fun get(id: Int): ScheduledTransaction?

    @Query("SELECT * FROM ScheduledTransaction WHERE OtherTransactionScheduleID=:id LIMIT 1")
    abstract fun getOther(id: Int): ScheduledTransaction?

    @Query("SELECT EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId)")
    abstract fun hasSplits(transactionId: Int): Boolean

    @Query("SELECT * FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId")
    abstract fun getSplits(transactionId: Int): List<ScheduledSplit>

    @Query("SELECT * FROM ScheduledSplit WHERE SplitID=:splitId")
    abstract fun getSplit(splitId: Int): ScheduledSplit?
}
