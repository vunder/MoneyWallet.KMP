package ru.alexeystarchikov.moneywallet.services.currency

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.services.Cache
import java.util.*

class ExchangeRateService(
    private val apiKey: String,
    private val mainCurrencyCode: String
) : Cache<String, CurrencyRateInfo> {
    @Serializable
    internal data class ResultsWrapper(val results: Map<String, ApiResult> = HashMap())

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
        @GET("convert")
        suspend fun getCurrencyRateAsync(
            @Query("apiKey") apiKey: String,
            @Query("q") codes: String?
        ): ResultsWrapper?
    }

    private var service: CurrencyService

    override suspend fun get(key: String): CurrencyRateInfo? {
        val apiResult = try {
            service.getCurrencyRateAsync(apiKey, "${key}_${mainCurrencyCode}")
        } catch (error: Exception) {
            CrashesHelper.logError(error, "ExchangeRateService.get")
            null
        }

        if (apiResult == null || apiResult.results.isEmpty() || apiResult.results.values.first().code.isEmpty())
            return null

        val info = apiResult.results.values.first()
        return CurrencyRateInfo(
            code = info.code,
            mainCode = info.mainCode,
            rate = info.rate,
            updateTime = Calendar.getInstance(Locale.getDefault()).time.time
        )
    }

    override suspend fun set(key: String, value: CurrencyRateInfo, expirationDate: Date?) {}

    init {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain: Interceptor.Chain ->
                val request = chain.request()
                val response = chain.proceed(request)
                if (!response.isSuccessful && response.code != 503) {
                    CrashesHelper.logError(response, "ExchangeRateService")
                }
                if (response.code == 400) {
                    return@addInterceptor okhttp3.Response.Builder()
                        .code(200)
                        .request(request)
                        .protocol(response.protocol)
                        .message(response.message)
                        .body("""{"results":{}}""".toResponseBody())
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
