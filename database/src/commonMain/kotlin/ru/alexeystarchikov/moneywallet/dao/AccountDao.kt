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
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import kotlin.uuid.Uuid

@Dao
interface AccountDao {
    @Query("UPDATE Account SET Balance=(SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=AccountID)")
    suspend fun updateAccountsBalance()

    @Query("UPDATE Account SET Balance=(SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=AccountID) WHERE AccountID=:id")
    suspend fun updateAccountBalance(id: Uuid)

    @Insert
    suspend fun addAccount(account: Account)

    @Insert
    suspend fun addGroup(group: AccountsGroup)

    @Insert
    suspend fun addPair(pair: AccountGroupPair)

    @Update
    suspend fun update(account: Account)

    @Update
    suspend fun update(group: AccountsGroup)

    @Delete
    suspend fun remove(account: Account)

    @Delete
    suspend fun remove(group: AccountsGroup)

    @Delete
    suspend fun remove(pair: AccountGroupPair)

    @Query("UPDATE Account SET Balance=:balance WHERE AccountID=:accountId")
    @ColumnTypeConverters(UUIDTypeConverter::class, BigDecimalTypeConverter::class)
    suspend fun updateBalance(accountId: Uuid, balance: BigDecimal)

    @get:Query("SELECT * FROM Account ORDER BY Name")
    val all: Flow<List<Account>>

    @Query("SELECT * FROM Account ORDER BY Name")
    suspend fun all(): List<Account>

    @RawQuery(observedEntities = [Account::class])
    fun queryFts(query: RoomRawQuery): Flow<List<Account>>

    fun query(query: String): Flow<List<Account>> {
        if (query.isBlank()) return all
        return queryFts(
            RoomRawQuery(
                "SELECT Account.* FROM Account INNER JOIN AccountFts ON Account.AccountID = AccountFts.id WHERE AccountFts MATCH ? ORDER BY Account.Name"
            ) { it.bindText(1, query) }
        )
    }

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    suspend fun get(id: Uuid): Account?

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    fun getLive(id: Uuid): Flow<Account?>

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId")
    @ColumnTypeConverters(BigDecimalTypeConverter::class)
    suspend fun getBalance(accountId: Uuid): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND date(`Transaction`.Date) < date(:date)")
    @ColumnTypeConverters(DateTypeConverter::class, BigDecimalTypeConverter::class)
    suspend fun getBalanceBeforeDate(accountId: Uuid, date: LocalDateTime): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND date(Date) >= date(:startDate) AND date(Date) < date(:endDate)")
    @ColumnTypeConverters(DateTypeConverter::class, BigDecimalTypeConverter::class)
    suspend fun getBalanceBetweenDates(
        accountId: Uuid,
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND Amount > 0 AND date(Date) >= date(:startDate) AND date(Date) < date(:endDate)")
    @ColumnTypeConverters(DateTypeConverter::class, BigDecimalTypeConverter::class)
    suspend fun getIncomesBetween(
        accountId: Uuid,
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND IsConfirmed=1")
    @ColumnTypeConverters(BigDecimalTypeConverter::class)
    fun getConfirmedBalance(accountId: Uuid): Flow<BigDecimal>

    @Query("SELECT ConsiderBalance FROM Account WHERE AccountID=:accountId")
    suspend fun isConsidered(accountId: Uuid): Boolean

    @Query("SELECT AccountID FROM Account WHERE IsOpen=1 ORDER BY Name LIMIT 1")
    suspend fun firstOpenId(): Uuid?

    @Query("SELECT AccountID FROM Account ORDER BY Name LIMIT 1")
    suspend fun firstId(): Uuid?

    @get:Query("SELECT * FROM AccountsGroup")
    val groups: Flow<List<AccountsGroup>>

    @Transaction
    @Query("SELECT * FROM AccountsGroup")
    fun groupsWithDetails(): Flow<List<AccountGroupDetails>>

    @Query("SELECT * FROM AccountsGroup WHERE AccountsGroupID=:id")
    fun getGroup(id: Uuid): Flow<AccountsGroup?>

    @Transaction
    @Query("SELECT * FROM AccountsGroup WHERE AccountsGroupID=:id")
    fun getGroupDetails(id: Uuid): Flow<AccountGroupDetails?>

    @Query("SELECT Account.AccountID FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID WHERE AccountGroupPair.ParentGroupAccountsGroupID=:groupId ORDER BY [Order]")
    fun getGroupAccountsIds(groupId: Uuid): Flow<List<Uuid>>

    @Query("DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=:groupId")
    suspend fun clearGroup(groupId: Uuid)

    @Query("SELECT * FROM Account WHERE CurrencyCurrencyID=:currencyId ORDER BY Name")
    suspend fun getAccountsWithCurrency(currencyId: Uuid): List<Account>

    @Query("SELECT COUNT(1) > 0 FROM ScheduledTransaction WHERE AccountAccountID=:accountId")
    fun hasProjection(accountId: Uuid): Flow<Boolean>

    @RawQuery(observedEntities = [Account::class])
    suspend fun query(query: RoomRawQuery): List<Account>

    @Query(
        """
        SELECT AccountAccountID
        FROM `Transaction`
        WHERE
          Date >= :startDate AND Date < :endDate
          AND OtherTransactionTransactionID IS NULL
        GROUP BY AccountAccountID
        ORDER BY COUNT(1) DESC
    """
    )
    @ColumnTypeConverters(DateTypeConverter::class, UUIDTypeConverter::class)
    suspend fun getAccountIdsByUsageRating(
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): List<Uuid>
}
