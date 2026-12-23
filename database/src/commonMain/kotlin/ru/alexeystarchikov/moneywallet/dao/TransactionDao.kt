package ru.alexeystarchikov.moneywallet.dao

import androidx.paging.PagingSource
import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.DaoReturnTypeConverters
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.RawQuery
import androidx.room3.RoomRawQuery
import androidx.room3.Update
import androidx.room3.paging.PagingSourceDaoReturnTypeConverter
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryAmount
import ru.alexeystarchikov.moneywallet.dao.pojo.DayAmount
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionExportModel
import ru.alexeystarchikov.moneywallet.dao.pojo.TransactionWithLocation
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.Split
import ru.alexeystarchikov.moneywallet.models.Transaction
import ru.alexeystarchikov.moneywallet.models.TransactionImage
import ru.alexeystarchikov.moneywallet.models.TransactionLocation
import kotlin.uuid.Uuid

@Dao
@DaoReturnTypeConverters(PagingSourceDaoReturnTypeConverter::class)
interface TransactionDao {
    @Insert
    suspend fun add(transaction: Transaction)

    @Insert
    suspend fun add(transactionLocation: TransactionLocation)

    @Insert
    suspend fun add(split: Split)

    @Insert
    suspend fun add(image: TransactionImage)

    @Update
    suspend fun update(transaction: Transaction)

    @Update
    suspend fun update(transactionLocation: TransactionLocation)

    @Update
    suspend fun update(split: Split)

    @Delete
    suspend fun remove(transaction: Transaction)

    @Delete
    suspend fun remove(split: Split)

    @Query("DELETE FROM `TransactionImage` WHERE TransactionImageID=:imageId")
    suspend fun removeImage(imageId: Uuid)

    @Query("DELETE FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    suspend fun removeLocation(transactionId: Uuid)

    @Query("SELECT * FROM `Transaction` WHERE TransactionID=:id LIMIT 1")
    suspend fun get(id: Uuid): Transaction?

    @Query("SELECT * FROM `Transaction` WHERE OtherTransactionTransactionID=:id LIMIT 1")
    suspend fun getOther(id: Uuid): Transaction?

    @Query("SELECT * FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    suspend fun getLocation(transactionId: Uuid): TransactionLocation?

    @Query("SELECT EXISTS(SELECT SplitID FROM Split WHERE ParentTransactionTransactionID=:transactionId)")
    suspend fun hasSplits(transactionId: Uuid): Boolean

    @Query("SELECT * FROM Split WHERE ParentTransactionTransactionID=:transactionId")
    suspend fun getSplits(transactionId: Uuid): List<Split>

    @Query("SELECT * FROM Split WHERE SplitID=:splitId")
    suspend fun getSplit(splitId: Uuid): Split?

    @Query("SELECT Number FROM `Transaction` WHERE (AccountAccountID=:accountId) AND CAST(CAST(Number as NUMBER) as TEXT) = Number ORDER BY Date DESC LIMIT 1")
    suspend fun getLatestNumber(accountId: Uuid): String?

    @Query("SELECT * FROM `Transaction` WHERE ReceiverReceiverID=:receiverId ORDER BY Date DESC LIMIT 1")
    suspend fun getLatestTransactionForReceiver(receiverId: Uuid): Transaction?

    @Query("SELECT count(1) > 0 FROM TransactionLocation WHERE ParentTransactionTransactionID=:transactionId")
    suspend fun hasLocation(transactionId: Uuid): Boolean

    @Query("SELECT count(1) > 0 FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    suspend fun hasImages(transactionId: Uuid): Boolean

    @Query("SELECT count(1) <= 0 FROM `Transaction`")
    suspend fun noTransactions(): Boolean

    @ColumnTypeConverters(DateTypeConverter::class)
    @Query("SELECT min(Date) FROM `Transaction` LIMIT 1")
    suspend fun minDate(): LocalDateTime?

    @ColumnTypeConverters(DateTypeConverter::class)
    @Query("SELECT max(Date) FROM `Transaction` LIMIT 1")
    suspend fun maxDate(): LocalDateTime?

    @RawQuery(observedEntities = [Transaction::class])
    fun getTransactionsFlow(query: RoomRawQuery): Flow<List<Transaction>>

    @RawQuery(observedEntities = [Transaction::class])
    suspend fun getTransactions(query: RoomRawQuery): List<Transaction>

    @RawQuery
    @ColumnTypeConverters(BigDecimalTypeConverter::class)
    suspend fun sumTransactions(query: RoomRawQuery): BigDecimal

    @RawQuery(observedEntities = [Transaction::class])
    @ColumnTypeConverters(BigDecimalTypeConverter::class)
    fun sumTransactionsLive(query: RoomRawQuery): Flow<BigDecimal>

    @RawQuery(observedEntities = [Transaction::class])
    fun countTransactionsLive(query: RoomRawQuery): Flow<Int>

    @RawQuery(observedEntities = [TransactionDetails::class])
    fun getTransactionsDetails(query: RoomRawQuery): PagingSource<Int, TransactionDetails>

    @RawQuery(observedEntities = [Transaction::class])
    fun getDayAmounts(query: RoomRawQuery): Flow<List<DayAmount>>

    @RawQuery(observedEntities = [Transaction::class, Split::class])
    fun getCategoryAmounts(query: RoomRawQuery): Flow<List<CategoryAmount>>

    @RawQuery(observedEntities = [TransactionDetails::class])
    fun getTransactionsDetailsList(query: RoomRawQuery): Flow<List<TransactionDetails>>

    @Query("SELECT * FROM TransactionImage WHERE ParentTransactionTransactionID=:transactionId")
    suspend fun getImages(transactionId: Uuid): List<TransactionImage>

    @RawQuery(observedEntities = [TransactionExportModel::class])
    suspend fun getExportTransactions(query: RoomRawQuery): List<TransactionExportModel>
}
