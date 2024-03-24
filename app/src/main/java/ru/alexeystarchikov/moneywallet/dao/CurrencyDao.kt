package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import java.util.*

@Dao
abstract class CurrencyDao {
    fun add(currency: Currency) {
        currency.id = UUID.randomUUID()
        addCurrency(currency)
    }

    @Insert
    protected abstract fun addCurrency(currency: Currency)

    @Update
    abstract fun update(currency: Currency)

    @Delete
    abstract fun remove(currency: Currency)

    @Query("DELETE FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    abstract fun removeRates(currencyId: UUID)

    @Query("SELECT * FROM Currency ORDER BY NOT IsMain, Name")
    abstract fun observeAll(): Flow<List<Currency>>

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    abstract operator fun get(id: UUID): Currency?

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    abstract fun byId(id: UUID): Flow<Currency?>

    @Query("SELECT Currency.* FROM Currency INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID WHERE Account.AccountID=:accountId")
    abstract fun getForAccount(accountId: UUID): Currency?

    @Query("SELECT Currency.* FROM Currency INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID WHERE Account.AccountID=:accountId")
    abstract fun getForAccountFlow(accountId: UUID): Flow<Currency>

    @Query("SELECT EXISTS(SELECT CurrencyID FROM Currency)")
    abstract fun hasItems(): Boolean

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    abstract fun mainCurrency(): Flow<Currency>

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    abstract fun main(): Currency?

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    abstract fun getRates(currencyId: UUID): List<CurrencyRate>

    @Query("SELECT * FROM Currency WHERE (ISOCode=:pattern) OR (Name=:pattern) LIMIT 1")
    abstract fun find(pattern: String): Currency?
}
