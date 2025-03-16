package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.uuid.Uuid

@Dao
abstract class CurrencyDao {
    suspend fun add(currency: Currency) {
        currency.id = Uuid.new()
        addCurrency(currency)
    }

    @Insert
    protected abstract suspend fun addCurrency(currency: Currency)

    @Update
    abstract suspend fun update(currency: Currency)

    @Delete
    abstract suspend fun remove(currency: Currency)

    @Query("SELECT * FROM Currency ORDER BY NOT IsMain, Name")
    abstract fun observeAll(): Flow<List<Currency>>

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    abstract suspend fun get(id: Uuid): Currency?

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    abstract fun byId(id: Uuid): Flow<Currency?>

    @Query("SELECT Currency.* FROM Currency INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID WHERE Account.AccountID=:accountId")
    abstract suspend fun getForAccount(accountId: Uuid): Currency?

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    abstract fun mainCurrency(): Flow<Currency>

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    abstract suspend fun main(): Currency?
}
