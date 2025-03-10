package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RewriteQueriesToDropUnusedColumns
import androidx.room.RoomRawQuery
import androidx.room.RoomWarnings
import ru.alexeystarchikov.moneywallet.models.BudgetCategory
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.SplitSumData
import ru.alexeystarchikov.moneywallet.models.SqlColumnInfo
import ru.alexeystarchikov.moneywallet.models.SqlSequence
import ru.alexeystarchikov.moneywallet.models.SqlTableInfo
import kotlin.uuid.Uuid

@Dao
abstract class ServiceDao {
    suspend fun vacuum() = exec(RoomRawQuery("VACUUM;"))
    suspend fun getUserVersion() = exec(RoomRawQuery("PRAGMA user_version;"))
    suspend fun integrityCheck() = execString(RoomRawQuery("PRAGMA integrity_check;"))
    suspend fun quickCheck() = execString(RoomRawQuery("PRAGMA quick_check;"))
    suspend fun reindex() = exec(RoomRawQuery("REINDEX"))

    @Query("SELECT (SELECT total(Amount) FROM Split WHERE Split.ParentTransactionTransactionID=`Transaction`.TransactionID) as SplitSum, `Transaction`.TransactionID, `Transaction`.Amount FROM `Transaction` WHERE SplitSum != 0 AND abs(SplitSum - `Transaction`.Amount) > 1e-6")
    abstract suspend fun querySplitSumData(): List<SplitSumData>

    @Query("SELECT * FROM sqlite_master WHERE sql IS NOT NULL AND type='table'")
    abstract suspend fun getTables(): List<SqlTableInfo>

    suspend fun getColumns(tableName: String): List<SqlColumnInfo> =
        getColumns(RoomRawQuery("pragma table_info('$tableName')"))

    @Query("SELECT * FROM CurrencyRate WHERE Date='0001-01-01 00:00:00'")
    abstract suspend fun getRatesWithEmptyDates(): List<CurrencyRate>

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId AND Date!='0001-01-01 00:00:00' ORDER BY Date DESC LIMIT 1")
    abstract suspend fun getRateWithLatestDate(currencyId: Uuid): List<CurrencyRate>

    @Query("SELECT MIN(BudgetCategoryID) AS BudgetCategoryID, CategoryCategoryID, ParentBudgetBudgetID, COUNT(*) as cnt FROM BudgetCategory GROUP BY ParentBudgetBudgetID, CategoryCategoryID HAVING cnt > 1")
    @RewriteQueriesToDropUnusedColumns
    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    abstract suspend fun getBudgetCategoryDuplicates(): List<BudgetCategory>

    @Query("DELETE FROM BudgetCategory WHERE BudgetCategoryID<>:budgetCategoryId AND CategoryCategoryID=:categoryId AND ParentBudgetBudgetID=:budgetId")
    abstract suspend fun deleteBudgetCategory(
        budgetCategoryId: Uuid,
        categoryId: Uuid,
        budgetId: Uuid
    )

    @Query("SELECT MAX(TransactionLocationID) FROM TransactionLocation GROUP BY ParentTransactionTransactionID HAVING COUNT(*)>1")
    abstract suspend fun getTransactionLocationDuplicates(): List<Uuid>

    @Query("DELETE FROM TransactionLocation WHERE TransactionLocationID=:id")
    abstract suspend fun deleteTransactionLocation(id: Uuid)

    @Query("SELECT * FROM sqlite_sequence WHERE name=:name")
    abstract suspend fun getSequence(name: String): SqlSequence?

    @RawQuery
    internal abstract suspend fun exec(query: RoomRawQuery): Int

    @RawQuery
    internal abstract suspend fun execString(query: RoomRawQuery): String

    @RawQuery
    internal abstract suspend fun getColumns(query: RoomRawQuery): List<SqlColumnInfo>
}