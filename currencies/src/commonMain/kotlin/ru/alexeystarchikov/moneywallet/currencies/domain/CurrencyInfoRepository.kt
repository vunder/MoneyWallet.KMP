package ru.alexeystarchikov.moneywallet.currencies.domain

import kotlinx.coroutines.flow.Flow

interface CurrencyInfoRepository {
    fun getCurrencyList(): Flow<List<CurrencyInfo>>
    fun getCurrencyRate(code: String, mainCode: String): Flow<CurrencyRateInfo?>
}
