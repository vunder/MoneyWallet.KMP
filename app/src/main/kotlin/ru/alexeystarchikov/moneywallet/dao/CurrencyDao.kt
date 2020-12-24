package ru.alexeystarchikov.moneywallet.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate

@Dao
interface CurrencyDao {
    @Insert
    fun add(currency: Currency): Long

    @Insert
    fun add(currencies: List<Currency>): LongArray

    @Insert
    fun add(currencyRate: CurrencyRate?): Long

    @Update
    fun update(currency: Currency)

    @Delete
    fun remove(currency: Currency)

    @Query("DELETE FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    fun removeRates(currencyId: Int)

    @get:Query("SELECT * FROM Currency")
    val all: List<Currency>

    @Query("SELECT * FROM Currency ORDER BY NOT IsMain, Name")
    fun observeAll(): LiveData<List<Currency>>

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    operator fun get(id: Int): Currency?

    @Query("SELECT Currency.* FROM Currency INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID WHERE Account.AccountID=:accountId")
    fun getForAccount(accountId: Int): Currency

    @Query("SELECT EXISTS(SELECT CurrencyID FROM Currency)")
    fun hasItems(): Boolean

    @get:Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    val mainCurrency: Currency?

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    fun getRates(currencyId: Int): List<CurrencyRate>

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    fun getRate(currencyId: Int): CurrencyRate?
}
