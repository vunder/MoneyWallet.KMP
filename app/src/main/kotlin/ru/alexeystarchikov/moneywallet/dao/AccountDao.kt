package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import java.math.BigDecimal

@Dao
interface AccountDao {
    @Insert
    fun add(account: Account?): Long

    @Insert
    fun add(group: AccountsGroup?): Long

    @Insert
    fun add(pair: AccountGroupPair?): Long

    @Update
    fun update(account: Account?)

    @Update
    fun update(group: AccountsGroup?)

    @Delete
    fun remove(account: Account?)

    @Delete
    fun remove(group: AccountsGroup?)

    @Delete
    fun remove(pair: AccountGroupPair?)

    @get:Query("SELECT * FROM Account ORDER BY Name")
    val all: LiveData<MutableList<Account>>

    @Query("SELECT * FROM Account ORDER BY Name")
    fun all(): List<Account>

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    operator fun get(id: Int): Account?

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    fun getLive(id: Int): LiveData<Account?>

    @Query("SELECT count() > 0 FROM Account")
    fun hasItems(): Boolean

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId")
    @TypeConverters(BigDecimalTypeConverter::class)
    fun getBalance(accountId: Int): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND IsConfirmed=1")
    @TypeConverters(BigDecimalTypeConverter::class)
    fun getConfirmedBalance(accountId: Int): LiveData<BigDecimal>

    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :name || '%' LIMIT 1")
    fun find(name: String?): Account?

    @Query("SELECT DISTINCT `Transaction`.AccountAccountID FROM `Transaction` JOIN `Transaction` AS OtherTransaction ON OtherTransaction.TransactionID=`Transaction`.OtherTransactionTransactionID WHERE OtherTransaction.AccountAccountID=:accountId")
    fun getRelatedAccounts(accountId: Int): List<Int>

    @Query("SELECT ConsiderBalance FROM Account WHERE AccountID=:accountId")
    fun isConsidered(accountId: Int): Boolean

    @Query("SELECT * FROM Account LIMIT 1")
    fun first(): Account?

    @get:Query("SELECT * FROM AccountsGroup")
    val groups: LiveData<List<AccountsGroup>>

    @Query("SELECT * FROM AccountsGroup WHERE AccountsGroupID=:id")
    fun getGroup(id: Int): AccountsGroup?

    @Query("SELECT Account.* FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID AND AccountGroupPair.ParentGroupAccountsGroupID=:groupId")
    fun getGroupAccounts(groupId: Int): List<Account>

    @Query("DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=:groupId")
    fun clearGroup(groupId: Int)

    @Query("SELECT * FROM Account WHERE CurrencyCurrencyID=:currencyId ORDER BY Name")
    fun getAccountsWithCurrency(currencyId: Int): List<Account>
}
