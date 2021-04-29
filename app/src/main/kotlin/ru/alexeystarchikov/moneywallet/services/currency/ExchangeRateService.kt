package ru.alexeystarchikov.moneywallet.services.currency

import com.google.gson.*
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.ExperimentalSerializationApi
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
    internal data class ApiResult(
            val code: String = "",
            val mainCode: String = "",
            val rate: Double = 0.0
    )

    private interface CurrencyService {
        @GET("convert?apiKey=" + BuildConfig.CurrenciesApiKey)
        suspend fun getCurrencyRateAsync(@Query("q") codes: String?): ApiResult?
    }

    private var service: CurrencyService

    override suspend fun get(key: String): CurrencyRateInfo? {
        val apiResult = try {
            service.getCurrencyRateAsync("${key}_${mainCurrencyCode}")
        } catch (error: Exception) {
            null
        }

        if (apiResult == null || apiResult.code.isEmpty())
            return null

        return CurrencyRateInfo(
                code = apiResult.code,
                mainCode = apiResult.mainCode,
                rate = apiResult.rate,
                updateTime = Calendar.getInstance(Locale.getDefault()).time.time
        )
    }

    override suspend fun set(key: String, value: CurrencyRateInfo, expirationDate: Date?) {}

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
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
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
