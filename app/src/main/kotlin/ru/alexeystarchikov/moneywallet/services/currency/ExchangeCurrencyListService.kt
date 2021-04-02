package ru.alexeystarchikov.moneywallet.services.currency

import com.google.gson.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.services.Cache
import java.lang.reflect.Type
import java.util.*

class ExchangeCurrencyListService : Cache<String, List<CurrencyInfo>> {
    private class CurrenciesList {
        var list: MutableList<CurrencyInfo> = ArrayList()
    }

    private interface CurrencyService {
        @GET("currencies?apiKey=" + BuildConfig.CurrenciesApiKey)
        suspend fun getCurrencyListAsync(): CurrenciesList
    }

    private class ListDeserializer : JsonDeserializer<CurrenciesList> {
        @Throws(JsonParseException::class)
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): CurrenciesList {
            val result = CurrenciesList()
            result.list = ArrayList()
            val jsonObject: JsonObject? = json.asJsonObject.getAsJsonObject("results")
            for ((key, value) in jsonObject?.entrySet() ?: emptySet()) {
                val obj = value.asJsonObject
                val model = CurrencyInfo(
                        code = key,
                        name = obj["currencyName"].asString,
                        suffix = obj["currencySymbol"]?.asString ?: ""
                )
                result.list.add(model)
            }
            return result
        }
    }

    private var service: CurrencyService

    override fun getAsync(key: String): Deferred<List<CurrencyInfo>?> =
            GlobalScope.async {
                return@async service.getCurrencyListAsync().list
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
        val gson = GsonBuilder()
                .registerTypeAdapter(CurrenciesList::class.java, ListDeserializer())
                .create()
        val retrofit = Retrofit.Builder()
                .baseUrl(API_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
        service = retrofit.create(CurrencyService::class.java)
    }

    companion object {
        private const val API_BASE_URL = "https://free.currconv.com/api/v7/"
    }
}
