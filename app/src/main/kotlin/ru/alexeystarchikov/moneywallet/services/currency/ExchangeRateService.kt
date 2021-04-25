package ru.alexeystarchikov.moneywallet.services.currency

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.services.Cache
import java.util.*

@ExperimentalSerializationApi
class ExchangeRateService(private val mainCurrencyCode: String) : Cache<String, CurrencyRateInfo> {
    @Serializable
    internal class RateResponse(
            val results: Map<String, ApiResult>
    )

    @Serializable
    internal data class ApiResult(
            @SerialName("fr")
            val code: String = "",
            @SerialName("to")
            val mainCode: String = "",
            @SerialName("val")
            val rate: Double = 0.0
    )

    private interface CurrencyService {
        @GET("convert?apiKey=" + BuildConfig.CurrenciesApiKey)
        suspend fun getCurrencyRateAsync(@Query("q") codes: String?): RateResponse
    }

    private var service: CurrencyService

    override fun getAsync(key: String): Deferred<CurrencyRateInfo?> =
            GlobalScope.async {
                val apiResult = try {
                    service.getCurrencyRateAsync("${key}_${mainCurrencyCode}").results.values.firstOrNull()
                } catch (error: Exception) {
                    null
                }

                if (apiResult == null || apiResult.code.isEmpty())
                    return@async null

                return@async CurrencyRateInfo(
                        code = apiResult.code,
                        mainCode = apiResult.mainCode,
                        rate = apiResult.rate,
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
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
                .baseUrl(API_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
        service = retrofit.create(CurrencyService::class.java)
    }

    companion object {
        private const val API_BASE_URL = "https://free.currconv.com/api/v7/"
    }
}
