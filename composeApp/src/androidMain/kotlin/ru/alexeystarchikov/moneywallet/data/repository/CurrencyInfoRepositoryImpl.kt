package ru.alexeystarchikov.moneywallet.data.repository

import android.content.Context
import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfo
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRateInfo
import ru.alexeystarchikov.moneywallet.services.Cache
import ru.alexeystarchikov.moneywallet.services.MapCache
import ru.alexeystarchikov.moneywallet.services.StoreCache
import ru.alexeystarchikov.moneywallet.services.currency.ExchangeCurrencyListService
import ru.alexeystarchikov.moneywallet.services.currency.ExchangeRateService
import ru.alexeystarchikov.moneywallet.services.expirationDays
import ru.alexeystarchikov.moneywallet.services.jsonSerializer

class CurrencyInfoRepositoryImpl internal constructor(
    private val context: Context,
    private val client: HttpClient
) : CurrencyInfoRepository {
    private val job = Job()
    private val coroutineScope = CoroutineScope(Dispatchers.IO + job)
    private val listCache: Cache<String, List<CurrencyInfo>> by lazy {
        MapCache<List<CurrencyInfo>>()
            .compose(StoreCache(context, "CurrencyList").jsonSerializer())
            .compose(ExchangeCurrencyListService(client).reuseInflight(coroutineScope), expirationDays(7))
    }
    private val exchangeService: ExchangeRateService by lazy { ExchangeRateService(client) }

    override fun getCurrencyList(): Flow<List<CurrencyInfo>> {
        return flow {
            val list = listCache.get("currencies")
            check(list != null)
            emit(list)
        }
    }

    override fun getCurrencyRate(code: String, mainCode: String): Flow<CurrencyRateInfo?> {
        check(code.isNotBlank())
        check(mainCode.isNotBlank())

        return flow {
            val rate = exchangeService.get(mainCode, code)
            emit(rate)
        }
    }
}
