package ru.alexeystarchikov.moneywallet.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduleHistoryDetails
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledSplit
import ru.alexeystarchikov.moneywallet.models.HistoryScheduledTransaction
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

@Dao
interface HistoryScheduledTransactionDao {
    @Insert
    suspend fun add(transaction: HistoryScheduledTransaction)

    @Insert
    suspend fun add(split: HistoryScheduledSplit)

    @Update
    suspend fun update(transaction: HistoryScheduledTransaction)

    @Query(
        """
SELECT
    hst.*,
    EXISTS(SELECT 1 FROM HistoryScheduledSplit WHERE ParentTransactionHistoryScheduleID=hst.HistoryScheduleID) as HasSplits,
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
    @TypeConverters(UUIDTypeConverter::class)
    @Transaction
    fun getHistory(scheduledTransactionId: Uuid): PagingSource<Int, ScheduleHistoryDetails>

    //4 - ScheduleEditHistory.Postpone
    @Query("SELECT * FROM HistoryScheduledTransaction WHERE ParentScheduledTransactionID=:scheduledTransactionId AND EditMode<>4 ORDER BY ProcessingDate DESC, PayedCount DESC LIMIT 1")
    fun getLastHistory(scheduledTransactionId: Uuid): Flow<HistoryScheduledTransaction?>

    @Query("SELECT ExecutedTransactionId FROM HistoryScheduledTransaction WHERE HistoryScheduleID=:id LIMIT 1")
    @TypeConverters(UUIDTypeConverter::class)
    fun getTransactionId(id: Uuid): Flow<Uuid?>
}
