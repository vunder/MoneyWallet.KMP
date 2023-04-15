package ru.alexeystarchikov.moneywallet.dao.repositories

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.CurrencyRate
import java.util.UUID

class CurrencyRepository(private val mDao: CurrencyDao) : CurrencyDao() {
    override fun addCurrency(currency: Currency) =
        mDao.add(currency)

    override fun update(currency: Currency) =
        mDao.update(currency)

    override fun remove(currency: Currency) =
        mDao.remove(currency)

    override fun removeRates(currencyId: UUID) =
        mDao.removeRates(currencyId)

    override fun observeAll(): Flow<List<Currency>> =
        mDao.observeAll()

    override fun get(id: UUID): Currency?  =
        mDao.get(id)

    override fun byId(id: UUID): Flow<Currency?> =
        mDao.byId(id)

    override fun getForAccount(accountId: UUID): Currency =
        mDao.getForAccount(accountId)

    override fun getForAccountFlow(accountId: UUID): Flow<Currency> =
        mDao.getForAccountFlow(accountId)

    override fun hasItems(): Boolean =
        mDao.hasItems()

    override fun mainCurrency(): Flow<Currency> {
        TODO("Not yet implemented")
    }

    override fun getRates(currencyId: UUID): List<CurrencyRate> =
        mDao.getRates(currencyId)

    override fun find(pattern: String): Currency? =
        mDao.find(pattern)
}
