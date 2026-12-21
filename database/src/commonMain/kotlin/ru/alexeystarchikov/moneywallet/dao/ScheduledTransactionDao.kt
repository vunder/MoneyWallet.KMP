package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.RawQuery
import androidx.room3.RoomRawQuery
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleDetails
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.ScheduledSplit
import ru.alexeystarchikov.moneywallet.models.ScheduledTransaction
import kotlin.uuid.Uuid

@Dao
interface ScheduledTransactionDao {
    @Insert
    suspend fun add(transaction: ScheduledTransaction)

    @Insert
    suspend fun add(split: ScheduledSplit)

    @Update
    suspend fun update(scheduledTransaction: ScheduledTransaction)

    @ColumnTypeConverters(DateTypeConverter::class)
    @Query("UPDATE ScheduledTransaction SET PayedCount=:payedCount, NextPayDate=:nextPayDate WHERE ScheduleID=:id")
    suspend fun updateSchedule(id: Uuid, payedCount: Int, nextPayDate: LocalDateTime)

    @Update
    suspend fun update(scheduledSplit: ScheduledSplit)

    @Delete
    suspend fun remove(scheduledTransaction: ScheduledTransaction)

    @Query("DELETE FROM ScheduledSplit WHERE ParentTransactionScheduleID=:scheduledTransactionId")
    suspend fun removeSplits(scheduledTransactionId: Uuid)

    @Delete
    suspend fun remove(scheduledSplit: ScheduledSplit)

    @Query("SELECT * FROM ScheduledTransaction WHERE Type>0 ORDER BY NextPayDate")
    suspend fun getSchedule(): List<ScheduledTransaction>

    @Query("SELECT * FROM ScheduledTransaction WHERE Type = -1 AND date('now', '+1 day') > NextPayDate ORDER BY NextPayDate")
    suspend fun getAccountInterestSchedule(): List<ScheduledTransaction>

    @Query("SELECT * FROM ScheduledTransaction WHERE Type<0 AND AccountAccountID=:accountId LIMIT 1")
    suspend fun getAccountInterestSchedule(accountId: Uuid): ScheduledTransaction?

    @RawQuery(observedEntities = [ScheduledTransaction::class])
    fun getScheduleFlow(query: RoomRawQuery): Flow<List<ScheduledTransaction>>

    @Query("SELECT * FROM ScheduledTransaction WHERE ScheduleID=:id LIMIT 1")
    suspend fun get(id: Uuid): ScheduledTransaction?

    @Query("SELECT * FROM ScheduledTransaction WHERE OtherTransactionScheduleID=:id LIMIT 1")
    suspend fun getOther(id: Uuid): ScheduledTransaction?

    @Query("SELECT * FROM ScheduledSplit WHERE ParentTransactionScheduleID=:transactionId")
    suspend fun getSplits(transactionId: Uuid): List<ScheduledSplit>

    @Query("SELECT * FROM ScheduledSplit WHERE SplitID=:splitId")
    suspend fun getSplit(splitId: Uuid): ScheduledSplit?

    @Transaction
    @ColumnTypeConverters(DateTypeConverter::class)
    @Query(
        """
SELECT
    t.*,
    EXISTS(SELECT 1 FROM ScheduledSplit WHERE ParentTransactionScheduleID=t.ScheduleID) as HasSplits,
    Account.Name AS AccountName,
    Account.Type AS AccountType,
    Account.CurrencyCurrencyID AS AccountCurrencyID,
    COALESCE(Receiver.FullName, Receiver.Name) AS ReceiverName,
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
    t.Type >= 0
    AND Account.AccountId=:accountId
ORDER BY t.NextPayDate
"""
    )
    fun getProjectionFlow(accountId: Uuid): Flow<List<ScheduleDetails>>

    @Transaction
    @ColumnTypeConverters(DateTypeConverter::class)
    @Query(
        """
SELECT
    t.*,
    EXISTS(SELECT 1 FROM ScheduledSplit WHERE ParentTransactionScheduleID=t.ScheduleID) as HasSplits,
    Account.Name AS AccountName,
    Account.Type AS AccountType,
    Account.CurrencyCurrencyID AS AccountCurrencyID,
    COALESCE(Receiver.FullName, Receiver.Name) AS ReceiverName,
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
    t.Type >= 0
ORDER BY t.NextPayDate
"""
    )
    fun getProjectionFlow(): Flow<List<ScheduleDetails>>

    @Transaction
    @ColumnTypeConverters(DateTypeConverter::class)
    @Query(
        """
SELECT
    t.*,
    EXISTS(SELECT 1 FROM ScheduledSplit WHERE ParentTransactionScheduleID=t.ScheduleID) as HasSplits,
    Account.Name AS AccountName,
    Account.Type AS AccountType,
    Account.CurrencyCurrencyID AS AccountCurrencyID,
    COALESCE(Receiver.FullName, Receiver.Name) AS ReceiverName,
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
    t.Type >= 0
    AND date(t.NextPayDate)=date(:date)
ORDER BY t.NextPayDate
"""
    )
    fun getScheduleOnDate(date: LocalDateTime): Flow<List<ScheduleDetails>>

    @Transaction
    @ColumnTypeConverters(DateTypeConverter::class)
    @Query(
        """
SELECT
    t.*,
    EXISTS(SELECT 1 FROM ScheduledSplit WHERE ParentTransactionScheduleID=t.ScheduleID) as HasSplits,
    Account.Name AS AccountName,
    Account.Type AS AccountType,
    Account.CurrencyCurrencyID AS AccountCurrencyID,
    COALESCE(Receiver.FullName, Receiver.Name) AS ReceiverName,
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
"""
    )
    fun getScheduleDetails(): Flow<List<ScheduleDetails>>

    @Query(
        """
        SELECT t.* FROM `ScheduledTransaction` t
        LEFT JOIN Account a ON a.AccountID=t.AccountAccountID
        WHERE a.AccountID IS NULL
    """
    )
    suspend fun getSchedulesWithoutAccount(): List<ScheduledTransaction>
}
