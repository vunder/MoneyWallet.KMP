package ru.alexeystarchikov.moneywallet.data.repository

import android.content.Context
import kotlinx.coroutines.flow.*
import ru.alexeystarchikov.moneywallet.services.Cache
import ru.alexeystarchikov.moneywallet.services.MapCache
import ru.alexeystarchikov.moneywallet.services.StoreCache
import ru.alexeystarchikov.moneywallet.services.currency.*
import ru.alexeystarchikov.moneywallet.services.jsonSerializer

class CurrencyInfoRepositoryImpl internal constructor(private val context: Context) : CurrencyInfoRepository {
    private val listCache: Cache<String, List<CurrencyInfo>> by lazy {
        MapCache<List<CurrencyInfo>>()
            .compose(StoreCache(context, "CurrencyList").jsonSerializer())
            .compose(ExchangeCurrencyListService())
    }
    private var mainCode: String = ""
    private lateinit var _rateCache: Cache<String, CurrencyRateInfo>
    private val rateCache: Cache<String, CurrencyRateInfo>
        get() {
            if (!::_rateCache.isInitialized)
                _rateCache = createRateCache(mainCode)
            return _rateCache
        }

    private fun setMainCurrency(code: String) {
        if (mainCode != code) {
            mainCode = code
            if (::_rateCache.isInitialized)
                _rateCache = createRateCache(mainCode)
        }
    }

    override fun getCurrencyList(): Flow<List<CurrencyInfo>> {
        return flow {
            val list = listCache.getAsync("list").await()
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
            val rate = rateCache.getAsync(code).await()
            emit(rate)
        }
    }

    private fun createRateCache(code: String): Cache<String, CurrencyRateInfo> =
        MapCache<CurrencyRateInfo>()
            .compose(StoreCache(context, "CurrencyRate").jsonSerializer())
            .compose(FreeCurrencyRateService(code))
            .compose(ExchangeRateService(code))
}
