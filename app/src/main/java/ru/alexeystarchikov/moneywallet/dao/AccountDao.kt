package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountGroupDetails
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.AccountGroupPair
import ru.alexeystarchikov.moneywallet.models.AccountsGroup
import ru.alexeystarchikov.moneywallet.models.BigDecimalTypeConverter
import java.math.BigDecimal

@Dao
abstract class AccountDao {
    fun add(account: Account): Int {
        account.id = lastAccountId() + 1
        addAccount(account)
        return account.id
    }

    fun add(group: AccountsGroup): Int {
        group.id = lastAccountsGroupId() + 1
        addGroup(group)
        return group.id
    }

    fun add(pair: AccountGroupPair): Int {
        pair.id = lastAccountGroupPairId() + 1
        addPair(pair)
        return pair.id
    }

    @Query("SELECT AccountID from Account ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastAccountId(): Int

    @Insert
    protected abstract fun addAccount(account: Account)

    @Query("SELECT AccountsGroupID from AccountsGroup ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastAccountsGroupId(): Int

    @Insert
    protected abstract fun addGroup(group: AccountsGroup)

    @Query("SELECT AccountGroupPairID from AccountGroupPair ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastAccountGroupPairId(): Int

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

    @get:Query("SELECT * FROM Account ORDER BY Name")
    abstract val all: Flow<List<Account>>

    @get:Transaction
    @get:Query("SELECT * FROM Account ORDER BY Name")
    abstract val allWithCurrency: Flow<List<AccountWithCurrency>>

    @Query("SELECT * FROM Account ORDER BY Name")
    abstract fun all(): List<Account>

    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    abstract fun query(query: String): Flow<List<Account>>

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    abstract operator fun get(id: Int): Account?

    @Query("SELECT * FROM Account WHERE AccountID=:id")
    abstract fun getLive(id: Int): Flow<Account?>

    @Query("SELECT EXISTS(SELECT AccountID FROM Account)")
    abstract fun hasItems(): Boolean

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId")
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun getBalance(accountId: Int): BigDecimal

    @Query("SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=:accountId AND IsConfirmed=1")
    @TypeConverters(BigDecimalTypeConverter::class)
    abstract fun getConfirmedBalance(accountId: Int): Flow<BigDecimal>

    @Query("SELECT * FROM Account WHERE Name LIKE '%' || :name || '%' LIMIT 1")
    abstract fun find(name: String?): Account?

    @Query("SELECT DISTINCT `Transaction`.AccountAccountID FROM `Transaction` JOIN `Transaction` AS OtherTransaction ON OtherTransaction.TransactionID=`Transaction`.OtherTransactionTransactionID WHERE OtherTransaction.AccountAccountID=:accountId")
    abstract fun getRelatedAccounts(accountId: Int): List<Int>

    @Query("SELECT ConsiderBalance FROM Account WHERE AccountID=:accountId")
    abstract fun isConsidered(accountId: Int): Boolean

    @Query("SELECT * FROM Account LIMIT 1")
    abstract fun first(): Account?

    @get:Query("SELECT * FROM AccountsGroup")
    abstract val groups: Flow<List<AccountsGroup>>

    @get:Transaction
    @get:Query("SELECT * FROM AccountsGroup")
    abstract val groupsWithDetails: Flow<List<AccountGroupDetails>>

    @Query("SELECT * FROM AccountsGroup WHERE AccountsGroupID=:id")
    abstract fun getGroup(id: Int): AccountsGroup?

    @Query("SELECT Account.* FROM AccountGroupPair INNER JOIN Account ON AccountGroupPair.AccountAccountID=Account.AccountID AND AccountGroupPair.ParentGroupAccountsGroupID=:groupId")
    abstract fun getGroupAccounts(groupId: Int): List<Account>

    @Query("DELETE FROM AccountGroupPair WHERE ParentGroupAccountsGroupID=:groupId")
    abstract fun clearGroup(groupId: Int)

    @Query("SELECT * FROM Account WHERE CurrencyCurrencyID=:currencyId ORDER BY Name")
    abstract fun getAccountsWithCurrency(currencyId: Int): List<Account>
}
