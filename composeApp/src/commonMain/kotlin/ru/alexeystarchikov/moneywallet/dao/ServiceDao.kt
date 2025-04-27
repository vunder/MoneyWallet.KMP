package ru.alexeystarchikov.moneywallet.dao

import androidx.constraintlayout.compose.platform.annotation.SuppressWarnings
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
interface ServiceDao {
    @Query("SELECT (SELECT total(Amount) FROM Split WHERE Split.ParentTransactionTransactionID=`Transaction`.TransactionID) as SplitSum, `Transaction`.TransactionID, `Transaction`.Amount FROM `Transaction` WHERE SplitSum != 0 AND abs(SplitSum - `Transaction`.Amount) > 1e-6")
    suspend fun querySplitSumData(): List<SplitSumData>

    @Query("SELECT * FROM sqlite_master WHERE sql IS NOT NULL AND type='table'")
    suspend fun getTables(): List<SqlTableInfo>

    suspend fun getColumns(tableName: String): List<SqlColumnInfo> =
        getColumns(RoomRawQuery("pragma table_info('$tableName')"))

    @Query("SELECT * FROM CurrencyRate WHERE Date='0001-01-01 00:00:00'")
    suspend fun getRatesWithEmptyDates(): List<CurrencyRate>

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId AND Date!='0001-01-01 00:00:00' ORDER BY Date DESC LIMIT 1")
    suspend fun getRateWithLatestDate(currencyId: Uuid): List<CurrencyRate>

    @RewriteQueriesToDropUnusedColumns
    @Query("SELECT MIN(BudgetCategoryID) AS BudgetCategoryID, CategoryCategoryID, ParentBudgetBudgetID FROM BudgetCategory GROUP BY ParentBudgetBudgetID, CategoryCategoryID HAVING COUNT(1) > 1")
    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    suspend fun getBudgetCategoryDuplicates(): List<BudgetCategory>

    @Query("DELETE FROM BudgetCategory WHERE BudgetCategoryID<>:budgetCategoryId AND CategoryCategoryID=:categoryId AND ParentBudgetBudgetID=:budgetId")
    suspend fun deleteBudgetCategory(
        budgetCategoryId: Uuid,
        categoryId: Uuid,
        budgetId: Uuid
    )

    @Query("SELECT MAX(TransactionLocationID) FROM TransactionLocation GROUP BY ParentTransactionTransactionID HAVING COUNT(*)>1")
    suspend fun getTransactionLocationDuplicates(): List<Uuid>

    @Query("DELETE FROM TransactionLocation WHERE TransactionLocationID=:id")
    suspend fun deleteTransactionLocation(id: Uuid)

    @Query("SELECT * FROM sqlite_sequence WHERE name=:name")
    suspend fun getSequence(name: String): SqlSequence?

    @RawQuery
    suspend fun exec(query: RoomRawQuery): Int

    @RawQuery
    suspend fun execString(query: RoomRawQuery): String

    @RawQuery
    suspend fun getColumns(query: RoomRawQuery): List<SqlColumnInfo>
}
