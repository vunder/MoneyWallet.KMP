package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import java.util.*

@Dao
abstract class ScheduledTransactionDao {
    fun add(scheduledTransaction: ScheduledTransaction) {
        scheduledTransaction.id = UUID.randomUUID()
        addTransaction(scheduledTransaction)
    }

    fun add(scheduledSplit: ScheduledSplit) {
        scheduledSplit.id = UUID.randomUUID()
        addSplit(scheduledSplit)
    }

    @Insert
    protected abstract fun addTransaction(transaction: ScheduledTransaction)

    @Insert
    protected abstract fun addSplit(split: ScheduledSplit)

    @Update
    abstract fun update(scheduledTransaction: ScheduledTransaction)

    @Update
    abstract fun update(scheduledSplit: ScheduledSplit)

    @Delete
    abstract fun remove(scheduledTransaction: ScheduledTransaction)

    @Query("DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=:scheduledTransactionId")
    abstract fun removeSplits(scheduledTransactionId: UUID)

    @Delete
    abstract fun remove(scheduledSplit: ScheduledSplit)

    @Query("DELETE FROM ScheduledSplit WHERE SplitID=:scheduledSplitId")
    abstract fun removeSplit(scheduledSplitId: UUID)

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
    @Transaction
    @Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 ORDER BY NextPayDate")
    abstract fun liveScheduleDetails(): Flow<List<ScheduledTransactionDetails>>

    /**
     * Returns list of actual transfer recurrences with details
     */
    @Transaction
    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID IN (SELECT OtherTransactionScheduleID FROM ScheduledTransaction WHERE Type<>0 AND OtherTransactionScheduleID IS NOT NULL) ORDER BY NextPayDate")
    abstract fun liveScheduleTransferDetails(): Flow<List<ScheduledTransactionDetails>>

    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID=:id LIMIT 1")
    abstract operator fun get(id: UUID): ScheduledTransaction?

    @Query("SELECT * FROM ScheduledTransaction WHERE OtherTransactionScheduleID=:id LIMIT 1")
    abstract fun getOther(id: UUID): ScheduledTransaction?

    @Query("SELECT EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId)")
    abstract fun hasSplits(transactionId: UUID): Boolean

    @Query("SELECT * FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId")
    abstract fun getSplits(transactionId: UUID): List<ScheduledSplit>

    @Query("SELECT * FROM ScheduledSplit WHERE SplitID=:splitId")
    abstract fun getSplit(splitId: UUID): ScheduledSplit?

    /**
     * Returns list of actual recurrences with details
     */
    @Transaction
    @Query("SELECT * FROM ScheduledTransaction WHERE Type<>0 AND date(NextPayDate)<=date(:date) ORDER BY NextPayDate")
//    @TypeConverters(DateTypeConverter::class)
    abstract fun latestScheduleDetails(date: String): Flow<List<ScheduledTransactionDetails>>

    /**
     * Returns list of actual transfer recurrences with details
     */
    @Transaction
    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID IN (SELECT OtherTransactionScheduleID FROM ScheduledTransaction WHERE Type<>0 AND OtherTransactionScheduleID IS NOT NULL AND date(NextPayDate)<=date(:date)) ORDER BY NextPayDate")
    abstract fun latestScheduleTransferDetails(date: String): Flow<List<ScheduledTransactionDetails>>
}
