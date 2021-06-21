package ru.alexeystarchikov.moneywallet.services.currency

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.services.Cache
import java.util.*
import kotlin.collections.HashMap

class ExchangeCurrencyListService(
    private val apiKey: String
) : Cache<String, List<CurrencyInfo>> {
    @Serializable
    private class CurrenciesList {
        var results: Map<String, CurrencyInfo> = HashMap()
    }

    private interface CurrencyService {
        @GET("currencies")
        suspend fun getCurrencyListAsync(@Query("apiKey") apiKey: String): CurrenciesList
    }

    private var service: CurrencyService

    override suspend fun get(key: String): List<CurrencyInfo> =
            service.getCurrencyListAsync(apiKey).results.values.toList()

    override suspend fun set(key: String, value: List<CurrencyInfo>, expirationDate: Date?) {}

    init {
        val okHttpClient = OkHttpClient.Builder()
                .addInterceptor { chain: Interceptor.Chain ->
                    val request = chain.request()
                    val response = chain.proceed(request)
                    if (!response.isSuccessful) {
                        CrashesHelper.logError(response, "ExchangeCurrencyListService")
                    }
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
