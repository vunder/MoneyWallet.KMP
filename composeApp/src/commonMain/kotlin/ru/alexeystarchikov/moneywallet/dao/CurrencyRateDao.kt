package ru.alexeystarchikov.moneywallet.dao

import androidx.constraintlayout.compose.platform.annotation.SuppressWarnings
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomWarnings
import androidx.room.TypeConverters
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDateTime
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import ru.alexeystarchikov.moneywallet.models.DateTypeConverter
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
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

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId ORDER BY Date DESC LIMIT 1")
    suspend fun get(currencyId: Uuid): CurrencyRate?

    @Query("SELECT * FROM (SELECT *, min(abs(strftime('%s', 'now')-strftime('%s', Date)+(:seconds))) as diff FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId)")
    @TypeConverters(UUIDTypeConverter::class)
    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    suspend fun getActualRate(
        currencyId: Uuid,
        seconds: Int = currentPlatform.timeZoneSeconds
    ): CurrencyRate

    @Query("SELECT * FROM (SELECT *, min(abs(strftime('%s', :date)-strftime('%s', Date)+(:seconds))) as diff FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId)")
    @TypeConverters(UUIDTypeConverter::class, DateTypeConverter::class)
    @SuppressWarnings(RoomWarnings.QUERY_MISMATCH)
    suspend fun getActualRate(
        currencyId: Uuid,
        date: LocalDateTime?,
        seconds: Int = currentPlatform.timeZoneSeconds
    ): CurrencyRate

    @Query("SELECT * FROM CurrencyRate WHERE ParentCurrencyCurrencyID=:currencyId")
    suspend fun rates(currencyId: Uuid): List<CurrencyRate>
}