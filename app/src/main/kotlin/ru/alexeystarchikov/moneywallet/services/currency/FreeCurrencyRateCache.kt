package ru.alexeystarchikov.moneywallet.services.currency

import com.google.gson.*
import com.jakewharton.retrofit2.adapter.kotlin.coroutines.CoroutineCallAdapterFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import ru.alexeystarchikov.moneywallet.services.Cache
import java.lang.reflect.Type
import java.util.*

class FreeCurrencyRateCache(private val mainCurrencyCode: String) : Cache<String, CurrencyRateInfo> {
    internal interface CurrencyService {
        @GET("latest")
        fun getCurrencyRateAsync(@Query("symbols") codes: String?, @Query("base") base: String?): Deferred<CurrencyRateInfo?>
    }

    internal class CurrencyRateInfoDeserializer : JsonDeserializer<CurrencyRateInfo?> {
        @Throws(JsonParseException::class)
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): CurrencyRateInfo? {
            val jsonObject = json.asJsonObject.getAsJsonObject("rates")
            if (jsonObject.entrySet().isNullOrEmpty())
                return null

            return CurrencyRateInfo(
                code = jsonObject.entrySet().iterator().next().key,
                mainCode = json.asJsonObject["base"].asString,
                rate = 1 / jsonObject.entrySet().iterator().next().value.asDouble,
                updateTime = Calendar.getInstance(Locale.getDefault()).time
            )
        }
    }

    private var service: CurrencyService

    override fun getAsync(currencyCode: String): Deferred<CurrencyRateInfo?> =
        service.getCurrencyRateAsync(currencyCode, mainCurrencyCode)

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
        private const val API_BASE_URL = "https://api.exchangeratesapi.io/"
    }
}
