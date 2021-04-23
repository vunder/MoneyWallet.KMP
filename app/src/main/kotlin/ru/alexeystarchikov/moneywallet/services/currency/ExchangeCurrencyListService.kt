package ru.alexeystarchikov.moneywallet.services.currency

import com.google.gson.*
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.GET
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.services.Cache
import java.util.*

class ExchangeCurrencyListService : Cache<String, List<CurrencyInfo>> {
    @Serializable
    class CurrenciesList(
        val results: Map<String, CurrencyInfo>
    )

    private interface CurrencyService {
        @GET("currencies?apiKey=" + BuildConfig.CurrenciesApiKey)
        suspend fun getCurrencyListAsync(): CurrenciesList
    }

    private var service: CurrencyService

    override fun getAsync(key: String): Deferred<List<CurrencyInfo>?> =
            GlobalScope.async {
                return@async service.getCurrencyListAsync().results.map { it.value }
            }

    override fun setAsync(key: String, value: List<CurrencyInfo>, expirationDate: Date?): Deferred<Unit> =
            CompletableDeferred()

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
