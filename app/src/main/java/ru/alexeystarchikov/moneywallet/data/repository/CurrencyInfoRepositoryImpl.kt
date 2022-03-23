package ru.alexeystarchikov.moneywallet.data.repository

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.services.*
import ru.alexeystarchikov.moneywallet.services.currency.*

class CurrencyInfoRepositoryImpl internal constructor(private val context: Context) :
    CurrencyInfoRepository {
    private val job = Job()
    private val coroutineScope = CoroutineScope(Dispatchers.IO + job)
    private val listCache: Cache<String, List<CurrencyInfo>> by lazy {
        MapCache<List<CurrencyInfo>>()
            .compose(StoreCache(context, "CurrencyList").jsonSerializer())
            .compose(ExchangeCurrencyListService().reuseInflight(coroutineScope), expirationDays(7))
    }
    private val exchangeService: ExchangeRateService by lazy { ExchangeRateService() }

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
