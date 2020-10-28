package ru.alexeystarchikov.moneywallet.data.repository

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfo
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.services.currency.CurrencyRateInfo

class CurrencyInfoRepositoryImpl : CurrencyInfoRepository {
    override fun getCurrencyList(): Flow<CurrencyInfo> {
        TODO("Not yet implemented")
    }

    override fun getCurrencyRate(code: String): Flow<CurrencyRateInfo> {
        TODO("Not yet implemented")
    }
}
