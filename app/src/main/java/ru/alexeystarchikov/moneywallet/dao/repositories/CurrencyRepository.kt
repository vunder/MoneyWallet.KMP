package ru.alexeystarchikov.moneywallet.dao.repositories

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import java.util.UUID

class CurrencyRepository(private val mDatabase: MoneyWalletDatabase) : CurrencyDao() {
    override fun addCurrency(currency: Currency) {
        TODO("Not yet implemented")
    }

    override fun update(currency: Currency) {
        TODO("Not yet implemented")
    }

    override fun remove(currency: Currency) {
        TODO("Not yet implemented")
    }

    override fun removeRates(currencyId: UUID) {
        TODO("Not yet implemented")
    }

    override val all: List<Currency>
        get() = TODO("Not yet implemented")

    override fun observeAll(): Flow<List<Currency>> {
        TODO("Not yet implemented")
    }

    override fun get(id: UUID): Currency? {
        TODO("Not yet implemented")
    }

    override fun byId(id: UUID): Flow<Currency?> {
        TODO("Not yet implemented")
    }

    override fun getForAccount(accountId: UUID): Currency {
        TODO("Not yet implemented")
    }

    override fun hasItems(): Boolean {
        TODO("Not yet implemented")
    }

    override val mainCurrency: Currency
        get() = TODO("Not yet implemented")

    override fun mainCurrency(): Flow<Currency> {
        TODO("Not yet implemented")
    }

    override fun getRates(currencyId: UUID): List<CurrencyRate> {
        TODO("Not yet implemented")
    }

    override fun find(pattern: String): Currency? {
        TODO("Not yet implemented")
    }

}
