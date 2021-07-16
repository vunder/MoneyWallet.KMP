package ru.alexeystarchikov.moneywallet.data.repository

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.services.*
import ru.alexeystarchikov.moneywallet.services.currency.*

class CurrencyInfoRepositoryImpl internal constructor(private val context: Context) : CurrencyInfoRepository {
    private val job = Job()
    private val coroutineScope = CoroutineScope(Dispatchers.IO + job)
    private val listCache: Cache<String, List<CurrencyInfo>> by lazy {
        MapCache<List<CurrencyInfo>>()
                .compose(StoreCache(context, "CurrencyList").jsonSerializer())
                .compose(ExchangeCurrencyListService("28d3923e4de9c7d37906").reuseInflight(coroutineScope), expirationDays(7))
                .compose(ExchangeCurrencyListService("7f873517430c3a325ca6").reuseInflight(coroutineScope), expirationDays(7))
                .compose(ExchangeCurrencyListService("717457403ab7feed364e").reuseInflight(coroutineScope), expirationDays(7))
                .compose(ExchangeCurrencyListService("717457403ab7feed364e").reuseInflight(coroutineScope), expirationDays(7))
    }
    private var mainCode: String = ""
    private val locker = Any()
    private lateinit var rateCache: Cache<String, CurrencyRateInfo>

    private fun setMainCurrency(code: String) {
        synchronized(locker) {
            if (mainCode != code) {
                mainCode = code
                rateCache = createRateCache(mainCode)
            }
        }
    }

    override fun getCurrencyList(): Flow<List<CurrencyInfo>> {
        return flow {
            val list = listCache.get("list")
            check(list != null)
            emit(list)
        }
    }


    override fun getCurrencyRate(code: String, mainCode: String): Flow<CurrencyRateInfo?> {
        check(code.isNotBlank())
        check(mainCode.isNotBlank())
        setMainCurrency(mainCode)
        check(this.mainCode.isNotBlank())

        return flow {
            val rate = rateCache.get(code)
            emit(rate)
        }
    }

    private fun createRateCache(code: String): Cache<String, CurrencyRateInfo> =
            MapCache<CurrencyRateInfo>()
                    .compose(StoreCache(context, "CurrencyRate_${code}").jsonSerializer())
                    .compose(ExchangeRateService("28d3923e4de9c7d37906", code).reuseInflight(coroutineScope), expirationDays(2))
                    .compose(ExchangeRateService("7f873517430c3a325ca6", code).reuseInflight(coroutineScope), expirationDays(2))
                    .compose(ExchangeRateService("717457403ab7feed364e", code).reuseInflight(coroutineScope), expirationDays(2))
                    .compose(ExchangeRateService("0dc1804790a0b4e523e2", code).reuseInflight(coroutineScope), expirationDays(2))
}
