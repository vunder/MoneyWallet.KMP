package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.uuid.Uuid

@Dao
interface CurrencyDao {
    @Insert
    suspend fun add(currency: Currency)

    @Update
    suspend fun update(currency: Currency)

    @Delete
    suspend fun remove(currency: Currency)

    @Query("SELECT * FROM Currency ORDER BY NOT IsMain, Name")
    fun observeAll(): Flow<List<Currency>>

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    suspend fun get(id: Uuid): Currency?

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    fun byId(id: Uuid): Flow<Currency?>

    @Query("SELECT Currency.* FROM Currency INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID WHERE Account.AccountID=:accountId")
    suspend fun getForAccount(accountId: Uuid): Currency?

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    fun mainCurrency(): Flow<Currency>

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    suspend fun main(): Currency?
}
