package ru.alexeystarchikov.moneywallet.dao

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.CurrencyRate

@Dao
abstract class CurrencyRateDao {
    fun add(rate: CurrencyRate): Int {
        rate.id = lastRateId() + 1
        addRate(rate)
        return rate.id
    }

    @Query("SELECT RateID from CurrencyRate ORDER BY 1 DESC LIMIT 1")
    protected abstract fun lastRateId(): Int

    @Insert
    protected abstract fun addRate(rate: CurrencyRate)

    @Delete
    abstract fun delete(rates: List<CurrencyRate>)

    @Delete
    abstract fun remove(rate: CurrencyRate)

    @Query("DELETE FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    abstract fun removeRates(currencyId: Int)

    @Update
    abstract fun update(rate: CurrencyRate)

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    abstract fun getForCurrency(currencyId: Int): List<CurrencyRate>

    @get:Query("SELECT * FROM CurrencyRate")
    abstract val all: List<CurrencyRate>

    @Query("SELECT * FROM CurrencyRate")
    abstract fun all(): Flow<List<CurrencyRate>>

    @Query("SELECT Rate FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    abstract fun getRateForCurrency(currencyId: Int): Double

    // Under Android 11 (SDK 30) sort is processing with error: DESC is not really working and results are vice versa:
    // with DESC sort we're getting the oldest rates
    @Query("SELECT * FROM (SELECT * FROM CurrencyRate ORDER BY Date DESC) GROUP BY ParentCurrencyCurrencyID ORDER BY Date DESC")
    abstract fun latestRates(): Flow<List<CurrencyRate>>

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    abstract fun getLatestCurrencyRate(currencyId: Int): CurrencyRate?

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    abstract operator fun get(currencyId: Int): CurrencyRate?
}
