package ru.alexeystarchikov.moneywallet.services.currency

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.http.GET
import ru.alexeystarchikov.moneywallet.core.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.services.Cache
import java.net.SocketTimeoutException
import java.util.*

class ExchangeCurrencyListService : Cache<String, List<CurrencyInfo>> {
    @Serializable
    private class CurrenciesList {
        var currencies: List<CurrencyInfo> = mutableListOf()
    }

    private interface CurrencyService {
        @GET("currency")
        suspend fun getCurrencyListAsync(): CurrenciesList
    }

    private var service: CurrencyService

    override suspend fun get(key: String): List<CurrencyInfo> =
        service.getCurrencyListAsync().currencies

    override suspend fun set(key: String, value: List<CurrencyInfo>, expirationDate: Date?) {}

    init {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain: Interceptor.Chain ->
                val request = chain.request()
                val response = try {
                    chain.proceed(request)
                } catch (ex: SocketTimeoutException) {
                    okhttp3.Response.Builder()
                        .code(200)
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .message("")
                        .body("""{"currencies":[]}""".toResponseBody())
                        .build()
                }
                if (!response.isSuccessful && response.code != 503) {
                    CrashesHelper.logError(response, "ExchangeCurrencyListService")
                }
                if (response.code == 400) {
                    return@addInterceptor okhttp3.Response.Builder()
                        .code(200)
                        .request(request)
                        .protocol(response.protocol)
                        .message(response.message)
                        .body("""{"currencies":[]}""".toResponseBody())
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
        private const val API_BASE_URL = "https://money-wallet.net/currencies-api/"
    }
}
