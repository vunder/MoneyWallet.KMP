package ru.alexeystarchikov.moneywallet.services.currency

import kotlinx.coroutines.flow.Flow

interface CurrencyInfoRepository {
    fun getCurrencyList(): Flow<CurrencyInfo>
    fun getCurrencyRate(code: String): Flow<CurrencyRateInfo>
}
