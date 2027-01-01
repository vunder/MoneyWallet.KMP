package ru.alexeystarchikov.moneywallet.dao

import androidx.paging.PagingSource
import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import kotlin.uuid.Uuid

@Dao
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
interface HistoryScheduledTransactionDao {
    @Insert
    suspend fun add(transaction: HistoryScheduledTransaction)

    @Insert
    suspend fun add(split: HistoryScheduledSplit)

    @Update
    suspend fun update(transaction: HistoryScheduledTransaction)

    // EditMode: 1 - Edit, 4 - Postpone. PlannedDate skips postpones, except for edits
    @Query(
        """
SELECT
    hst.*,
    EXISTS(SELECT 1 FROM HistoryScheduledSplit WHERE ParentTransactionHistoryScheduleID=hst.HistoryScheduleID) as HasSplits,
    CASE
        WHEN hst.EditMode IN (1, 5, 6, 8) THEN (
            SELECT ph.HistoryScheduleID
            FROM HistoryScheduledTransaction ph
            WHERE ph.ParentScheduledTransactionID = hst.ParentScheduledTransactionID
              AND ph.Type > 0
              AND (
                  ph.ProcessingDate < hst.ProcessingDate
                  OR (ph.ProcessingDate = hst.ProcessingDate AND ph.PayedCount < hst.PayedCount)
              )
              AND ph.EditMode IN (0, 1)
            ORDER BY ph.ProcessingDate DESC, ph.PayedCount DESC
            LIMIT 1
        )
        ELSE (
            SELECT ph.HistoryScheduleID
            FROM HistoryScheduledTransaction ph
            WHERE ph.ParentScheduledTransactionID = hst.ParentScheduledTransactionID
              AND ph.Type > 0
              AND (
                  ph.ProcessingDate < hst.ProcessingDate
                  OR (ph.ProcessingDate = hst.ProcessingDate AND ph.PayedCount < hst.PayedCount)
              )
            ORDER BY ph.ProcessingDate DESC, ph.PayedCount DESC
            LIMIT 1
        )
    END as PreviousHistoryScheduleID,
    (
        SELECT ph.NextPayDate
        FROM HistoryScheduledTransaction ph
        WHERE ph.ParentScheduledTransactionID = hst.ParentScheduledTransactionID
          AND ph.Type > 0
          AND (
              ph.ProcessingDate < hst.ProcessingDate
              OR (ph.ProcessingDate = hst.ProcessingDate AND ph.PayedCount < hst.PayedCount)
          )
          AND (hst.EditMode = 1 OR ph.EditMode <> 4)
        ORDER BY ph.ProcessingDate DESC, ph.PayedCount DESC
        LIMIT 1
    ) as PlannedDate,
    (
        SELECT ph.NextPayDate
        FROM HistoryScheduledTransaction ph
        WHERE ph.ParentScheduledTransactionID = hst.ParentScheduledTransactionID
          AND ph.Type > 0
          AND (
              ph.ProcessingDate < hst.ProcessingDate
              OR (ph.ProcessingDate = hst.ProcessingDate AND ph.PayedCount < hst.PayedCount)
          )
        ORDER BY ph.ProcessingDate DESC, ph.PayedCount DESC
        LIMIT 1
    ) as DueDate,
    Account.CurrencyCurrencyID AS AccountCurrencyID
FROM HistoryScheduledTransaction hst
JOIN Account ON Account.AccountID=hst.AccountAccountID
LEFT JOIN HistoryScheduledTransaction ohst ON ohst.HistoryScheduleID=hst.OtherTransactionHistoryScheduleID
LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ohst.AccountAccountID
WHERE
  hst.ParentScheduledTransactionID=:scheduledTransactionId
  AND hst.Type>0
ORDER BY ProcessingDate DESC, PayedCount DESC
    """
    )
    @Transaction
    fun getHistory(scheduledTransactionId: Uuid): PagingSource<Int, ScheduleHistoryDetails>

    @Query(
        """
SELECT
    hst.*,
    EXISTS(SELECT 1 FROM HistoryScheduledSplit WHERE ParentTransactionHistoryScheduleID=hst.HistoryScheduleID) as HasSplits,
    NULL as PreviousHistoryScheduleID,
    NULL as PlannedDate,
    NULL as DueDate,
    Account.CurrencyCurrencyID AS AccountCurrencyID
FROM HistoryScheduledTransaction hst
JOIN Account ON Account.AccountID=hst.AccountAccountID
LEFT JOIN HistoryScheduledTransaction ohst ON ohst.HistoryScheduleID=hst.OtherTransactionHistoryScheduleID
LEFT JOIN Account OtherAccount ON OtherAccount.AccountID=ohst.AccountAccountID
WHERE hst.HistoryScheduleID=:historyScheduleId
LIMIT 1
    """
    )
    @Transaction
    suspend fun getHistoryItem(historyScheduleId: Uuid): ScheduleHistoryDetails?

    //4 - ScheduleEditHistory.Postpone
    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId AND EditMode<>4 ORDER BY ProcessingDate DESC, PayedCount DESC LIMIT 1")
    fun getLastHistory(scheduledTransactionId: Uuid): Flow<HistoryScheduledTransaction?>

    /** Latest processing date of the schedule's history, postpones included. */
    @Query("SELECT MAX(ProcessingDate) FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId")
    @ColumnTypeConverters(DateTypeConverter::class)
    suspend fun getLastProcessingDate(scheduledTransactionId: Uuid): LocalDateTime?

    @Query("SELECT ExecutedTransactionId FROM HistoryScheduledTransaction WHERE HistoryScheduleID=:id LIMIT 1")
    suspend fun getTransactionId(id: Uuid): Uuid?
}
