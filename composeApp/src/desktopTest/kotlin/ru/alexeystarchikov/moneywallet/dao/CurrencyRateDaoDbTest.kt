package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class CurrencyRateDaoDbTest {
    private val database =
        MoneyWalletDatabaseInternal.createInstance(Room.inMemoryDatabaseBuilder<MoneyWalletDatabaseInternal>())
    private val dao = database.currencyRateDao

    @AfterTest
    fun tearDown() {
        database.close()
    }

    private suspend fun addRate(currency: Currency, daysFromNow: Int, rate: Double) {
        val now = currentLocalDateTime()
        dao.add(
            CurrencyRate(
                id = Uuid.random(),
                parentCurrencyId = currency.id,
                date = now.date.plus(daysFromNow, DateTimeUnit.DAY).atTime(now.time),
                rate = rate
            )
        )
    }

    @Test
    fun `actualRates has the rate closest to now for every currency`() = runTest {
        val dollar = Currency(id = Uuid.random())
        val euro = Currency(id = Uuid.random())
        database.currencyDao.add(dollar)
        database.currencyDao.add(euro)
        addRate(dollar, daysFromNow = -30, rate = 1.0)
        addRate(dollar, daysFromNow = -2, rate = 2.0)
        addRate(dollar, daysFromNow = 30, rate = 3.0)
        addRate(euro, daysFromNow = -400, rate = 4.0)

        // A new database has default currencies with rates too
        val rates = dao.actualRates().first().filter { it.parentCurrencyId in setOf(dollar.id, euro.id) }

        assertEquals(
            mapOf<Uuid?, Double?>(dollar.id to 2.0, euro.id to 4.0),
            rates.associate { it.parentCurrencyId to it.rate }
        )
        assertEquals(2, rates.size)
    }
}
