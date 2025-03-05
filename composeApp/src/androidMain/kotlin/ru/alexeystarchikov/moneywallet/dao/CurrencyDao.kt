package ru.alexeystarchikov.moneywallet.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.Currency
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Dao
abstract class CurrencyDao {
    fun add(currency: Currency) {
        currency.id = Uuid.new()
        addCurrency(currency)
    }

    @Insert
    protected abstract fun addCurrency(currency: Currency)

    @Update
    abstract fun update(currency: Currency)

    @Delete
    abstract fun remove(currency: Currency)

    @Query("SELECT * FROM Currency ORDER BY NOT IsMain, Name")
    abstract fun observeAll(): Flow<List<Currency>>

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    abstract operator fun get(id: Uuid): Currency?

    @Query("SELECT * FROM Currency WHERE CurrencyID=:id")
    abstract fun byId(id: Uuid): Flow<Currency?>

    @Query("SELECT Currency.* FROM Currency INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID WHERE Account.AccountID=:accountId")
    abstract fun getForAccount(accountId: Uuid): Currency?

    @Query("SELECT Currency.* FROM Currency INNER JOIN Account ON Account.CurrencyCurrencyID=Currency.CurrencyID WHERE Account.AccountID=:accountId")
    abstract fun getForAccountFlow(accountId: Uuid): Flow<Currency>

    @Query("SELECT EXISTS(SELECT CurrencyID FROM Currency)")
    abstract fun hasItems(): Boolean

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    abstract fun mainCurrency(): Flow<Currency>

    @Query("SELECT * FROM Currency WHERE IsMain=1 LIMIT 1")
    abstract fun main(): Currency?

    @Query("SELECT * FROM Currency WHERE (ISOCode=:pattern) OR (Name=:pattern) LIMIT 1")
    abstract fun find(pattern: String): Currency?
}
