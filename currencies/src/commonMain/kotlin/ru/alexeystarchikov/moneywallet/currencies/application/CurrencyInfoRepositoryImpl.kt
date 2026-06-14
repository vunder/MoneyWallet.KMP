package ru.alexeystarchikov.moneywallet.currencies.application

import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.currencies.domain.Cache
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfo
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyInfoRepository
import ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRateInfo
import ru.alexeystarchikov.moneywallet.currencies.extensions.expirationDays
import ru.alexeystarchikov.moneywallet.currencies.extensions.jsonSerializer
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.services.TimeService

class CurrencyInfoRepositoryImpl(
    dataStoreFactory: DataStoreFactory,
    private val client: HttpClient,
    private val crashLogger: CrashLogger,
    private val timeService: TimeService
) : CurrencyInfoRepository {
    private val job = Job()
    private val coroutineScope = CoroutineScope(Dispatchers.IO + job)
    private val listCache: Cache<String, List<CurrencyInfo>> by lazy {
        MapCache<List<CurrencyInfo>>()
            .compose(StoreCache(dataStoreFactory, "CurrencyList").jsonSerializer())
            .compose(
                ExchangeCurrencyListService(client, crashLogger).reuseInflight(coroutineScope),
                expirationDays(7)
            )
    }
    private val exchangeService: ExchangeRateService by lazy {
        ExchangeRateService(
            client,
            crashLogger,
            timeService
        )
    }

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
