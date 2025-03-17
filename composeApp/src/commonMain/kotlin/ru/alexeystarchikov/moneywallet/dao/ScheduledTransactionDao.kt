package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

@Dao
abstract class ScheduledTransactionDao {
    fun add(scheduledTransaction: ScheduledTransaction) {
        scheduledTransaction.id = Uuid.new()
        addTransaction(scheduledTransaction)
    }

    fun add(scheduledSplit: ScheduledSplit) {
        scheduledSplit.id = Uuid.new()
        addSplit(scheduledSplit)
    }

    @Insert
    protected abstract fun addTransaction(transaction: ScheduledTransaction)

    @Insert
    protected abstract fun addSplit(split: ScheduledSplit)

    @Update
    abstract fun update(scheduledTransaction: ScheduledTransaction)

    @TypeConverters(UUIDTypeConverter::class, DateTypeConverter::class)
    @Query("UPDATE ScheduledTransaction SET PayedCount=:payedCount, NextPayDate=:nextPayDate WHERE ScheduleID=:id")
    abstract fun updateSchedule(id: Uuid, payedCount: Int, nextPayDate: LocalDateTime)

    @Update
    abstract fun update(scheduledSplit: ScheduledSplit)

    @Delete
    abstract fun remove(scheduledTransaction: ScheduledTransaction)

    @Query("DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=:scheduledTransactionId")
    abstract fun removeSplits(scheduledTransactionId: Uuid)

    @Delete
    abstract fun remove(scheduledSplit: ScheduledSplit)

    @get:Query("SELECT * FROM ScheduledTransaction WHERE Type>0 ORDER BY NextPayDate")
    abstract val schedule: List<ScheduledTransaction>

    @get:Query("SELECT * FROM ScheduledTransaction WHERE Type = -1 AND date('now', '+1 day') > NextPayDate ORDER BY NextPayDate")
    abstract val accountInterestSchedule: List<ScheduledTransaction>

    @Query("SELECT * FROM ScheduledTransaction WHERE Type<0 AND AccountAccountID=:accountId LIMIT 1")
    abstract suspend fun getAccountInterestSchedule(accountId: Uuid): ScheduledTransaction?

    @RawQuery(observedEntities = [ScheduledTransaction::class])
    abstract fun getScheduleFlow(query: RoomRawQuery): Flow<List<ScheduledTransaction>>

    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID=:id LIMIT 1")
    abstract operator fun get(id: Uuid): ScheduledTransaction?

    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID=:id LIMIT 1")
    abstract suspend fun getItem(id: Uuid): ScheduledTransaction?

    @Query("SELECT * FROM ScheduledTransaction WHERE OtherTransactionScheduleID=:id LIMIT 1")
    abstract fun getOther(id: Uuid): ScheduledTransaction?

    @Query("SELECT EXISTS(SELECT SplitID FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId)")
    abstract fun hasSplits(transactionId: Uuid): Boolean

    @Query("SELECT * FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId")
    abstract fun getSplits(transactionId: Uuid): List<ScheduledSplit>

    @Query("SELECT * FROM ScheduledSplit WHERE SplitID=:splitId")
    abstract suspend fun getSplit(splitId: Uuid): ScheduledSplit?

    @Transaction
    @TypeConverters(DateTypeConverter::class)
    @Query("""
SELECT
    t.*,
    EXISTS(SELECT 1 FROM ScheduledSplit WHERE ParentTransactionScheduleID=t.ScheduleID) as HasSplits,
    Account.Name AS AccountName,
    Account.Type AS AccountType,
    Account.CurrencyCurrencyID AS AccountCurrencyID,
    Receiver.Name AS ReceiverName,
    Category.FullName AS CategoryName,
    Project.FullName AS ProjectName,
    OtherAccount.Name AS OtherAccountName,
    OtherAccount.Type AS OtherAccountType
FROM ScheduledTransaction t
JOIN Account ON Account.AccountID=t.AccountAccountID
LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID
LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID
LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID
LEFT JOIN ScheduledTransaction ot ON ot.ScheduleID=t.OtherTransactionScheduleID
LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID
WHERE
    t.Type > 0
    AND Account.AccountId=:accountId
ORDER BY t.NextPayDate
""")
    abstract fun getProjectionFlow(accountId: Uuid): Flow<List<ScheduleDetails>>

    @Transaction
    @TypeConverters(DateTypeConverter::class)
    @Query("""
SELECT
    t.*,
    EXISTS(SELECT 1 FROM ScheduledSplit WHERE ParentTransactionScheduleID=t.ScheduleID) as HasSplits,
    Account.Name AS AccountName,
    Account.Type AS AccountType,
    Account.CurrencyCurrencyID AS AccountCurrencyID,
    Receiver.Name AS ReceiverName,
    Category.FullName AS CategoryName,
    Project.FullName AS ProjectName,
    OtherAccount.Name AS OtherAccountName,
    OtherAccount.Type AS OtherAccountType
FROM ScheduledTransaction t
JOIN Account ON Account.AccountID=t.AccountAccountID
LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID
LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID
LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID
LEFT JOIN ScheduledTransaction ot ON ot.ScheduleID=t.OtherTransactionScheduleID
LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID
WHERE
    t.Type > 0
    AND date(t.NextPayDate)=date(:date)
ORDER BY t.NextPayDate
""")
    abstract fun getScheduleOnDate(date: LocalDateTime): Flow<List<ScheduleDetails>>

    @Transaction
    @TypeConverters(DateTypeConverter::class)
    @Query("""
SELECT
    t.*,
    EXISTS(SELECT 1 FROM ScheduledSplit WHERE ParentTransactionScheduleID=t.ScheduleID) as HasSplits,
    Account.Name AS AccountName,
    Account.Type AS AccountType,
    Account.CurrencyCurrencyID AS AccountCurrencyID,
    Receiver.Name AS ReceiverName,
    Category.FullName AS CategoryName,
    Project.FullName AS ProjectName,
    OtherAccount.Name AS OtherAccountName,
    OtherAccount.Type AS OtherAccountType
FROM ScheduledTransaction t
JOIN Account ON Account.AccountID=t.AccountAccountID
LEFT JOIN Receiver ON Receiver.ReceiverID=t.ReceiverReceiverID
LEFT JOIN Category ON Category.CategoryID=t.CategoryCategoryID
LEFT JOIN Project ON Project.ProjectID=t.ProjectProjectID
LEFT JOIN ScheduledTransaction ot ON ot.ScheduleID=t.OtherTransactionScheduleID
LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ot.AccountAccountID
WHERE
    t.Type>0
ORDER BY t.NextPayDate
""")
    abstract fun getScheduleDetails(): Flow<List<ScheduleDetails>>

    @Query(
        """
        SELECT t.* FROM `ScheduledTransaction` t
        LEFT JOIN Account a ON a.AccountID=t.AccountAccountID
        WHERE a.AccountID IS NULL
    """
    )
    abstract suspend fun getSchedulesWithoutAccount(): List<ScheduledTransaction>
}
