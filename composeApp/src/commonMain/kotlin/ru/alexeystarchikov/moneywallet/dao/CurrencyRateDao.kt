package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import kotlin.uuid.Uuid

@Dao
abstract class CurrencyRateDao {
    suspend fun add(rate: CurrencyRate) {
        rate.id = Uuid.new()
        addRate(rate)
    }

    @Insert
    protected abstract suspend fun addRate(rate: CurrencyRate)

    @Delete
    abstract suspend fun remove(rate: CurrencyRate)

    @Query("DELETE FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    abstract suspend fun removeRates(currencyId: Uuid)

    @Update
    abstract suspend fun update(rate: CurrencyRate)

    @Query("SELECT * FROM CurrencyRate")
    abstract fun all(): Flow<List<CurrencyRate>>

    @Query("SELECT Rate FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    abstract suspend fun getRateForCurrency(currencyId: Uuid): Double

    // Under Android 11 (SDK 30) sort is processing with error: DESC is not really working and results are vice versa:
    // with DESC sort we're getting the oldest rates
    @Query("SELECT * FROM (SELECT * FROM CurrencyRate ORDER BY Date DESC) GROUP BY ParentCurrencyCurrencyID ORDER BY Date DESC")
    abstract fun latestRates(): Flow<List<CurrencyRate>>

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    abstract suspend fun get(currencyId: Uuid): CurrencyRate?

    suspend fun getActualRate(currencyId: Uuid): Double {
        val seconds = currentPlatform.timeZoneSeconds
        val sql =
            "SELECT Rate FROM (SELECT *, min(abs(strftime('%s', 'now')-strftime('%s', Date)+($seconds))) as diff FROM CurrencyRate WHERE ParentCurrencyCurrencyID=?)"
        return exec(RoomRawQuery(sql) { it.bindText(1, currencyId.asString()) })
    }

    suspend fun getActualRate(currencyId: Uuid, date: LocalDateTime?): Double {
        val dateText = DateTypeConverter.toString(date)
        val seconds = currentPlatform.timeZoneSeconds
        val sql =
            "SELECT Rate FROM (SELECT *, min(abs(strftime('%s', ?)-strftime('%s', Date)+($seconds))) as diff FROM CurrencyRate WHERE ParentCurrencyCurrencyID=?)"
        return exec(RoomRawQuery(sql) {
            it.bindText(1, dateText)
            it.bindText(2, currencyId.asString())
        })
    }

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    abstract suspend fun rates(currencyId: Uuid): List<CurrencyRate>

    @RawQuery
    internal abstract suspend fun exec(query: RoomRawQuery): Double
}