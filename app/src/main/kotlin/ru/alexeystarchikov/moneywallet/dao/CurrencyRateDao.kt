package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import ru.alexeystarchikov.moneywallet.models.CurrencyRate

/**
 * Created by alexe on 31.08.2017.
 */
@Dao
interface CurrencyRateDao {
    @Insert
    fun addRange(rateList: List<CurrencyRate>): LongArray

    @Insert
    fun add(rate: CurrencyRate): Long

    @Delete
    fun delete(rates: List<CurrencyRate>)

    @Delete
    fun remove(rate: CurrencyRate)

    @Update
    fun update(rate: CurrencyRate)

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    fun getForCurrency(currencyId: Int): List<CurrencyRate>

    @get:Query("SELECT * FROM CurrencyRate")
    val all: List<CurrencyRate>

    @Query("SELECT Rate FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    fun getRateForCurrency(currencyId: Int): Double

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    fun getLatestCurrencyRate(currencyId: Int): CurrencyRate?
}
