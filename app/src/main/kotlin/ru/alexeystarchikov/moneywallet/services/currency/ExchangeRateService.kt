package ru.alexeystarchikov.moneywallet.services.currency

import com.google.gson.*
import com.jakewharton.retrofit2.adapter.kotlin.coroutines.CoroutineCallAdapterFactory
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
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.services.Cache
import java.lang.reflect.Type
import java.util.*

class ExchangeRateService(private val mainCurrencyCode: String) : Cache<String, CurrencyRateInfo> {
    internal data class ApiResult(
            val code: String = "",
            val mainCode: String = "",
            val rate: Double = 0.0
    )

    private interface CurrencyService {
        @GET("convert?apiKey=" + BuildConfig.CurrenciesApiKey)
        fun getCurrencyRateAsync(@Query("q") codes: String?): Deferred<ApiResult?>
    }

    private class ApiResultDeserializer : JsonDeserializer<ApiResult?> {
        @Throws(JsonParseException::class)
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): ApiResult? {
            val jsonObject: JsonObject? = json.asJsonObject.getAsJsonObject("results")
            if (jsonObject == null || jsonObject.entrySet().isNullOrEmpty())
                return ApiResult()

            val rateJsonObject = jsonObject.entrySet().iterator().next().value.asJsonObject
            return ApiResult(
                    code = rateJsonObject["fr"].asString,
                    mainCode = rateJsonObject["to"].asString,
                    rate = rateJsonObject["val"].asDouble
            )
        }
    }

    private var service: CurrencyService

    override fun getAsync(key: String): Deferred<CurrencyRateInfo?> =
            GlobalScope.async {
                val apiResult = service.getCurrencyRateAsync("${key}_${mainCurrencyCode}").await()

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
                    if (response.code() == 400) {
                        return@addInterceptor okhttp3.Response.Builder()
                                .code(200)
                                .request(request)
                                .protocol(response.protocol())
                                .message(response.message())
                                .body(response.body())
                                .build()
                    }
                    response
                }
                .build()
        val gson = GsonBuilder()
                .registerTypeAdapter(ApiResult::class.java, ApiResultDeserializer())
                .create()
        val retrofit = Retrofit.Builder()
                .baseUrl(API_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .addCallAdapterFactory(CoroutineCallAdapterFactory())
                .build()
        service = retrofit.create(CurrencyService::class.java)
    }

    companion object {
        private const val API_BASE_URL = "https://free.currconv.com/api/v7/"
    }
}
