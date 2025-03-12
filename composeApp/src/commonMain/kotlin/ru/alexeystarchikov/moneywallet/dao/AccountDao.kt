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
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import java.math.BigDecimal
import kotlin.uuid.Uuid

@Dao
abstract class AccountDao {
    fun add(account: Account) {
        account.id = Uuid.new()
        addAccount(account)
    }

    fun add(group: AccountsGroup) {
        group.id = Uuid.new()
        addGroup(group)
    }

    fun add(pair: AccountGroupPair) {
        pair.id = Uuid.new()
        addPair(pair)
    }

    suspend fun updateAccountsBalance() {
        exec(RoomRawQuery("UPDATE Account SET Balance=(SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=AccountID)"))
    }

    @Insert
    protected abstract fun addAccount(account: Account)

    @Insert
    protected abstract fun addGroup(group: AccountsGroup)

    @Insert
    protected abstract fun addPair(pair: AccountGroupPair)

    @Update
    abstract fun update(account: Account)

    @Update
    abstract fun update(group: AccountsGroup)

    @Delete
    abstract fun remove(account: Account)

    @Delete
    abstract fun remove(group: AccountsGroup)

    @Delete
    abstract fun remove(pair: AccountGroupPair)

    @Query("UPDATE Account SET Balance=:balance WHERE AccountID=:accountId")
    @TypeConverters(UUIDTypeConverter::class, BigDecimalTypeConverter::class)
    abstract suspend fun updateBalance(accountId: Uuid, balance: BigDecimal)

    @get:Query("SELECT * FROM Account ORDER BY Name")
    abstract val all: Flow<List<Account>>

    @Query("SELECT * FROM Account ORDER BY Name")
    abstract fun all(): List<Account>

    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    abstract fun query(query: String): Flow<List<Account>>

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    abstract operator fun get(id: Uuid): Account?

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    abstract fun getLive(id: Uuid): Flow<Account?>

    @Query("SELECT EXISTS(SELECT AccountID FROM Account)")
    abstract fun hasItems(): Boolean

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId")
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun getBalance(accountId: Uuid): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND date(`Transaction`.Date) < date(:date)")
    @TypeConverters(DateTypeConverter::class, BigDecimalTypeConverter::class)
    abstract fun getBalanceBeforeDate(accountId: Uuid, date: LocalDateTime): Flow<BigDecimal>

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND Amount > 0 AND date(Date) >= date(:startDate) AND date(Date) < date(:endDate)")
    @TypeConverters(DateTypeConverter::class, BigDecimalTypeConverter::class)
    abstract fun getIncomesBetween(
        accountId: Uuid,
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND IsConfirmed=1")
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun getConfirmedBalance(accountId: Uuid): Flow<BigDecimal>

    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :name || '%' LIMIT 1")
    abstract fun find(name: String?): Account?

    @Query("SELECT * FROM Account WHERE Name LIKE :name LIMIT 1")
    abstract fun findExact(name: String?): Account?

    @Query("SELECT DISTINCT `Transaction`.AccountAccountID FROM `Transaction` JOIN `Transaction` AS OtherTransaction ON OtherTransaction.TransactionID=`Transaction`.OtherTransactionTransactionID WHERE OtherTransaction.AccountAccountID=:accountId")
    abstract fun getRelatedAccounts(accountId: Uuid): List<Uuid>

    @Query("SELECT ConsiderBalance FROM Account WHERE AccountID=:accountId")
    abstract fun isConsidered(accountId: Uuid): Boolean

    @Query("SELECT * FROM Account LIMIT 1")
    abstract fun first(): Account?

    @Query("SELECT AccountID FROM Account WHERE IsOpen=1 ORDER BY Name LIMIT 1")
    abstract fun firstOpenId(): Uuid?

    @get:Query("SELECT * FROM AccountsGroup")
    abstract val groups: Flow<List<AccountsGroup>>

    @Transaction
    @Query("SELECT * FROM AccountsGroup")
    abstract fun groupsWithDetails(): Flow<List<AccountGroupDetails>>

    @Query("SELECT * FROM AccountsGroup WHERE AccountsGroupID=:id")
    abstract fun getGroup(id: Uuid): Flow<AccountsGroup?>

    @Transaction
    @Query("SELECT * FROM AccountsGroup WHERE AccountsGroupID=:id")
    abstract fun getGroupDetails(id: Uuid): Flow<AccountGroupDetails?>

//    @Query("SELECT Account.* FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID AND AccountGroupPair.ParentGroupAccountsGroupID=:groupId ORDER BY [Order]")
//    abstract fun getGroupAccounts(groupId: Uuid): Flow<List<Account>>

    @Query("SELECT Account.AccountID FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID WHERE AccountGroupPair.ParentGroupAccountsGroupID=:groupId ORDER BY [Order]")
    abstract fun getGroupAccountsIds(groupId: Uuid): Flow<List<Uuid>>

    @Query("DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=:groupId")
    abstract fun clearGroup(groupId: Uuid)

    @Query("SELECT * FROM Account WHERE CurrencyCurrencyID=:currencyId ORDER BY Name")
    abstract fun getAccountsWithCurrency(currencyId: Uuid): List<Account>

    @Query("SELECT COUNT(1) > 0 FROM ScheduledTransaction WHERE AccountAccountID=:accountId")
    abstract fun hasProjection(accountId: Uuid): Flow<Boolean>

    @RawQuery
    internal abstract suspend fun exec(query: RoomRawQuery): Int

    @RawQuery(observedEntities = [Account::class])
    abstract fun query(query: RoomRawQuery): List<Account>
}
