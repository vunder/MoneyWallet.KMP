package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.pojo.CurrencyWithRate
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate

@Dao
abstract class CurrencyDao {
    fun add(currency: Currency): Int {
        currency.id = lastCurrencyId() + 1
        addCurrency(currency)
        return currency.id
    }

    @Query("SELECT CurrencyID from Currency ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastCurrencyId(): Int

    @Insert
    protected abstract fun addCurrency(currency: Currency)

    @Update
    abstract fun update(currency: Currency)

    @Delete
    abstract fun remove(currency: Currency)

    @Query("DELETE FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    abstract fun removeRates(currencyId: Int)

    @get:Query("SELECT * FROM Currency")
    abstract val all: List<Currency>

    @get:Transaction
    @get:Query("SELECT * FROM Currency")
    abstract val allWithRate: Flow<List<CurrencyWithRate>>

    @Query("SELECT * FROM Currency ORDER BY NOT IsMain, Name")
    abstract fun observeAll(): LiveData<List<Currency>>

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    abstract operator fun get(id: Int): Currency?

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    abstract fun byId(id: Int): Flow<Currency?>

    @Query("SELECT Currency.* FROM Currency INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID WHERE Account.AccountID=:accountId")
    abstract fun getForAccount(accountId: Int): Currency

    @Query("SELECT EXISTS(SELECT CurrencyID FROM Currency)")
    abstract fun hasItems(): Boolean

    @get:Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    abstract val mainCurrency: Currency?

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    abstract fun mainCurrency(): Flow<Currency>

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    abstract fun getRates(currencyId: Int): List<CurrencyRate>
}
