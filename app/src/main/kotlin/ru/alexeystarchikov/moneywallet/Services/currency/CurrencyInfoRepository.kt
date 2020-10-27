package ru.alexeystarchikov.moneywallet.Services.currency

import kotlinx.coroutines.flow.Flow

interface CurrencyInfoRepository {
    fun getCurrencyList(): Flow<CurrencyInfo>
    fun getCurrencyRate(code: String): Flow<CurrencyRateInfo>
}
