package ru.alexeystarchikov.moneywallet.services.currency

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import ru.alexeystarchikov.moneywallet.services.Cache
import java.lang.Exception
import java.util.*

class FreeCurrencyRateService(private val mainCurrencyCode: String) : Cache<String, CurrencyRateInfo> {
    internal data class ApiResult(
            val base: String = "",
            val date: String = "",
            val rates: Map<String, Double> = mapOf(),
            val error: String = ""
    )

    private interface CurrencyService {
        @GET("v1/latest")
        suspend fun getCurrencyRateAsync(@Query("symbols") codes: String?, @Query("base") base: String?): ApiResult?
    }

    private var service: CurrencyService

    override fun getAsync(key: String): Deferred<CurrencyRateInfo?> =
            GlobalScope.async {
                // Changing base and convert currency to avoid additional division: 1/rate
                val apiResult = try {
                    service.getCurrencyRateAsync(mainCurrencyCode, key)
                } catch (error: Exception) {
                    null
                }

                if (apiResult == null || apiResult.rates.isEmpty())
                    return@async null

                return@async CurrencyRateInfo(
                        code = apiResult.base,
                        mainCode = apiResult.rates.toList().first().first,
                        rate = apiResult.rates.toList().first().second,
                        updateTime = Calendar.getInstance(Locale.getDefault()).time.time
                )
            }

    override fun setAsync(key: String, value: CurrencyRateInfo, expirationDate: Date?): Deferred<Unit> =
            CompletableDeferred()

    init {
        val okHttpClient = OkHttpClient.Builder()
                .addInterceptor { chain: Interceptor.Chain ->
                    val request = chain.request()
                    val response = chain.proceed(request)
                    if (response.code == 400) {
                        return@addInterceptor okhttp3.Response.Builder()
                                .code(200)
                                .request(request)
                                .protocol(response.protocol)
                                .message(response.message)
                                .body(response.body)
                                .build()
                    }
                    response
                }
                .build()
        val retrofit = Retrofit.Builder()
                .baseUrl(API_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        service = retrofit.create(CurrencyService::class.java)
    }

    companion object {
        private const val API_BASE_URL = "https://api.exchangeratesapi.io/"
    }
}
