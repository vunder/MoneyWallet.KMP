package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.models.*
import java.math.BigDecimal
import java.util.*

@Dao
abstract class AccountDao {
    fun add(account: Account) {
        account.id = UUID.randomUUID()
        addAccount(account)
    }

    fun add(group: AccountsGroup) {
        group.id = UUID.randomUUID()
        addGroup(group)
    }

    fun add(pair: AccountGroupPair) {
        pair.id = UUID.randomUUID()
        addPair(pair)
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
    abstract fun updateBalance(accountId: UUID, balance: BigDecimal)

    @get:Query("SELECT * FROM Account ORDER BY Name")
    abstract val all: Flow<List<Account>>

    @Transaction
    @Query("SELECT * FROM Account ORDER BY Name")
    abstract fun allWithCurrency(): Flow<List<AccountWithCurrency>>

    @Transaction
    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    abstract fun queryWithCurrency(query: String): Flow<List<AccountWithCurrency>>

    @Query("SELECT * FROM Account ORDER BY Name")
    abstract fun all(): List<Account>

    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    abstract fun query(query: String): Flow<List<Account>>

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    abstract operator fun get(id: UUID): Account?

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    abstract fun getLive(id: UUID): Flow<Account?>

    @Transaction
    @Query("SELECT * FROM Account WHERE AccountID=:id")
    abstract fun getWithCurrency(id: UUID): AccountWithCurrency?

    @Transaction
    @Query("SELECT * FROM Account WHERE AccountID=:id")
    abstract fun getWithCurrencyFlow(id: UUID): Flow<AccountWithCurrency?>

    @Query("SELECT EXISTS(SELECT AccountID FROM Account)")
    abstract fun hasItems(): Boolean

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId")
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun getBalance(accountId: UUID): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND date(`Transaction`.Date) < date(:date)")
    @TypeConverters(DateTypeConverter::class, BigDecimalTypeConverter::class)
    abstract fun getBalanceBeforeDate(accountId: UUID, date: Date): Flow<BigDecimal>

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND Amount > 0 AND date(Date) >= date(:startDate) AND date(Date) < date(:endDate)")
    @TypeConverters(DateTypeConverter::class, BigDecimalTypeConverter::class)
    abstract fun getIncomesBetween(accountId: UUID, startDate: Date, endDate: Date): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND IsConfirmed=1")
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun getConfirmedBalance(accountId: UUID): Flow<BigDecimal>

    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :name || '%' LIMIT 1")
    abstract fun find(name: String?): Account?

    @Query("SELECT * FROM Account WHERE Name LIKE :name LIMIT 1")
    abstract fun findExact(name: String?): Account?

    @Query("SELECT DISTINCT `Transaction`.AccountAccountID FROM `Transaction` JOIN `Transaction` AS OtherTransaction ON OtherTransaction.TransactionID=`Transaction`.OtherTransactionTransactionID WHERE OtherTransaction.AccountAccountID=:accountId")
    abstract fun getRelatedAccounts(accountId: UUID): List<UUID>

    @Query("SELECT ConsiderBalance FROM Account WHERE AccountID=:accountId")
    abstract fun isConsidered(accountId: UUID): Boolean

    @Query("SELECT * FROM Account LIMIT 1")
    abstract fun first(): Account?

    @Query("SELECT AccountID FROM Account WHERE IsOpen=1 ORDER BY Name LIMIT 1")
    abstract fun firstOpenId(): UUID?

    @Transaction
    @Query("SELECT * FROM Account LIMIT 1")
    abstract fun firstWithCurrency(): AccountWithCurrency?

    @get:Query("SELECT * FROM AccountsGroup")
    abstract val groups: Flow<List<AccountsGroup>>

    @Transaction
    @Query("SELECT * FROM AccountsGroup")
    abstract fun groupsWithDetails(): Flow<List<AccountGroupDetails>>

    @Query("SELECT * FROM AccountsGroup WHERE AccountsGroupID=:id")
    abstract fun getGroup(id: UUID): Flow<AccountsGroup?>

    @Transaction
    @Query("SELECT * FROM AccountsGroup WHERE AccountsGroupID=:id")
    abstract fun getGroupDetails(id: UUID): Flow<AccountGroupDetails?>

//    @Query("SELECT Account.* FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID AND AccountGroupPair.ParentGroupAccountsGroupID=:groupId ORDER BY [Order]")
//    abstract fun getGroupAccounts(groupId: UUID): Flow<List<Account>>

    @Query("SELECT Account.AccountID FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID WHERE AccountGroupPair.ParentGroupAccountsGroupID=:groupId ORDER BY [Order]")
    abstract fun getGroupAccountsIds(groupId: UUID): Flow<List<UUID>>

//    @Query("SELECT Account.* FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID WHERE AccountGroupPair.ParentGroupAccountsGroupID=:groupId ORDER BY [Order]")
//    abstract fun getAccounts(ids: List<UUID>): Flow<List<AccountWithCurrency>>

    @Transaction
    @Query("SELECT Account.* FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID WHERE AccountGroupPair.ParentGroupAccountsGroupID=:groupId ORDER BY [Order]")
    abstract fun getGroupAccountsWithCurrencies(groupId: UUID): Flow<List<AccountWithCurrency>>

    @Query("DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=:groupId")
    abstract fun clearGroup(groupId: UUID)

    @Query("SELECT * FROM Account WHERE CurrencyCurrencyID=:currencyId ORDER BY Name")
    abstract fun getAccountsWithCurrency(currencyId: UUID): List<Account>

    @Query("SELECT COUNT(1) > 0 FROM ScheduledTransaction WHERE AccountAccountID=:accountId")
    abstract fun hasProjection(accountId: UUID): Flow<Boolean>
}
