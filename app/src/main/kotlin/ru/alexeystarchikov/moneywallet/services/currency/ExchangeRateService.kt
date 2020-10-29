package ru.alexeystarchikov.moneywallet.services.currency

import com.google.gson.*
import com.jakewharton.retrofit2.adapter.kotlin.coroutines.CoroutineCallAdapterFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.services.Cache
import java.lang.reflect.Type
import java.util.*

class ExchangeRateService(private val mainCurrencyCode: String) : Cache<String, CurrencyRateInfo> {
    private interface CurrencyService {
        @GET("convert?apiKey=" + BuildConfig.CurrenciesApiKey)
        fun getCurrencyRateAsync(@Query("q") codes: String?): Deferred<CurrencyRateInfo?>
    }

    private class CurrencyRateInfoDeserializer : JsonDeserializer<CurrencyRateInfo?> {
        @Throws(JsonParseException::class)
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): CurrencyRateInfo? {
            val jsonObject = json.asJsonObject.getAsJsonObject("results")
            if (jsonObject.entrySet().isNullOrEmpty())
                return null

            val rateJsonObject = jsonObject.entrySet().iterator().next().value.asJsonObject
            return CurrencyRateInfo(
                code = rateJsonObject["fr"].asString,
                mainCode = rateJsonObject["to"].asString,
                rate = rateJsonObject["rate"].asDouble,
                updateTime = Calendar.getInstance(Locale.getDefault()).time.time
            )
        }
    }

    private var service: CurrencyService

    override fun getAsync(key: String): Deferred<CurrencyRateInfo?> =
        service.getCurrencyRateAsync("${key}_${mainCurrencyCode}")

    override fun setAsync(key: String, value: CurrencyRateInfo, expirationDate: Date?): Deferred<Unit> =
        CompletableDeferred()

    init {
        val gson = GsonBuilder()
            .registerTypeAdapter(CurrencyRateInfo::class.java, CurrencyRateInfoDeserializer())
            .create()
        val retrofit = Retrofit.Builder()
            .baseUrl(API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .addCallAdapterFactory(CoroutineCallAdapterFactory())
            .build()
        service = retrofit.create(CurrencyService::class.java)
    }

    companion object {
        private const val API_BASE_URL = "https://free.currconv.com/api/v7/"
    }
}
