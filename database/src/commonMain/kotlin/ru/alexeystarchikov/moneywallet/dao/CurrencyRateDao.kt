package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.ColumnTypeConverters
import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.RoomWarnings
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import kotlin.uuid.Uuid

@Dao
interface CurrencyRateDao {
    @Insert
    suspend fun add(rate: CurrencyRate)

    @Delete
    suspend fun remove(rate: CurrencyRate)

    @Query("DELETE FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    suspend fun removeRates(currencyId: Uuid)

    @Update
    suspend fun update(rate: CurrencyRate)

    @Query("SELECT * FROM CurrencyRate")
    fun all(): Flow<List<CurrencyRate>>

    @Query("SELECT Rate FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    suspend fun getRateForCurrency(currencyId: Uuid): Double

    // Under Android 11 (SDK 30) sort is processing with error: DESC is not really working and results are vice versa:
    // with DESC sort we're getting the oldest rates
    @Query("SELECT * FROM (SELECT * FROM CurrencyRate ORDER BY Date DESC) GROUP BY ParentCurrencyCurrencyID ORDER BY Date DESC")
    fun latestRates(): Flow<List<CurrencyRate>>

    /** The rate closest to now for every currency, the same one the dashboard total uses */
    @Query("SELECT * FROM (SELECT *, min(abs(strftime('%s', 'now')-strftime('%s', Date)+(:seconds))) as diff FROM CurrencyRate GROUP BY ParentCurrencyCurrencyID)")
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    fun actualRates(seconds: Int = currentPlatform.timeZoneSeconds): Flow<List<CurrencyRate>>

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    suspend fun get(currencyId: Uuid): CurrencyRate?

    @Query("SELECT * FROM (SELECT *, min(abs(strftime('%s', 'now')-strftime('%s', Date)+(:seconds))) as diff FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId)")
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    suspend fun getActualRate(
        currencyId: Uuid,
        seconds: Int = currentPlatform.timeZoneSeconds
    ): CurrencyRate

    @Query("SELECT * FROM (SELECT *, min(abs(strftime('%s', :date)-strftime('%s', Date)+(:seconds))) as diff FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId)")
    @ColumnTypeConverters(DateTypeConverter::class)
    @Suppress(RoomWarnings.QUERY_MISMATCH)
    suspend fun getActualRate(
        currencyId: Uuid,
        date: LocalDateTime?,
        seconds: Int = currentPlatform.timeZoneSeconds
    ): CurrencyRate

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    suspend fun rates(currencyId: Uuid): List<CurrencyRate>
}
