package ru.alexeystarchikov.moneywallet.Services

import com.google.gson.*
import com.google.gson.annotations.SerializedName
import io.reactivex.rxjava3.core.Single
import io.reactivex.rxjava3.schedulers.Schedulers
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import java.lang.reflect.Type
import java.util.*

class CurrencyListService {
    class CurrencyModel {
        @SerializedName("id")
        var code: String? = null

        @SerializedName("currencyName")
        var name: String? = null

        @SerializedName("currencySymbol")
        var suffix: String? = null
    }

    class RateInfo {
        var rate = 0.0
        var mainCode: String? = null
        var code: String? = null
        var updateTime: Date? = null
    }

    internal class CurrenciesList {
        var list: MutableList<CurrencyModel>? = null
    }

    internal interface CurrencyService {
        @GET("currencies?apiKey=" + BuildConfig.CurrenciesApiKey)
        fun currenciesList(): Single<CurrenciesList>

        @GET("convert?apiKey=" + BuildConfig.CurrenciesApiKey)
        fun currencyRate(@Query("q") codes: String?): Single<RateInfo?>?
    }

    internal interface FreeCurrencyService {
        @GET("latest")
        fun currencyRate(@Query("symbols") codes: String?, @Query("base") base: String?): Single<RateInfo?>
    }

    internal class ListDeserializer : JsonDeserializer<CurrenciesList> {
        @Throws(JsonParseException::class)
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): CurrenciesList {
            val result = CurrenciesList()
            result.list = ArrayList()
            val jsonObject = json.asJsonObject.getAsJsonObject("results")
            for ((key, value) in jsonObject.entrySet()) {
                val model = CurrencyModel()
                model.code = key
                val obj = value.asJsonObject
                model.name = obj["currencyName"].asString
                if (obj.has("currencySymbol")) {
                    model.suffix = obj["currencySymbol"].asString
                }
                result.list?.add(model)
            }
            return result
        }
    }

    internal class RateDeserializer : JsonDeserializer<RateInfo?> {
        @Throws(JsonParseException::class)
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): RateInfo? {
            var jsonObject = json.asJsonObject.getAsJsonObject("results")
            if (jsonObject == null || jsonObject.entrySet().isEmpty()) {
                return null
            }
            jsonObject = jsonObject.entrySet().iterator().next().value.asJsonObject
            val rate = RateInfo()
            rate.code = jsonObject["fr"].asString
            rate.mainCode = jsonObject["to"].asString
            rate.rate = jsonObject["val"].asDouble
            rate.updateTime = Calendar.getInstance(Locale.getDefault()).time
            return rate
        }
    }

    internal class FreeRateDeserializer : JsonDeserializer<RateInfo?> {
        @Throws(JsonParseException::class)
        override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): RateInfo? {
            val jsonObject = json.asJsonObject.getAsJsonObject("rates")
            if (jsonObject == null || jsonObject.entrySet().isEmpty()) {
                return null
            }
            val rate = RateInfo()
            rate.code = jsonObject.entrySet().iterator().next().key
            rate.mainCode = json.asJsonObject["base"].asString
            rate.rate = 1 / jsonObject.entrySet().iterator().next().value.asDouble
            rate.updateTime = Calendar.getInstance(Locale.getDefault()).time
            return rate
        }
    }

    private val service: CurrencyService
    private val freeService: FreeCurrencyService
    fun currenciesList(): Single<List<CurrencyModel>?> {
        return service.currenciesList().doOnError { }.map { x: CurrenciesList -> x.list }
    }

    fun getRate(code: String?, mainCode: String?): Single<RateInfo?> {
//        return service.currencyRate(code + "_" + mainCode).doOnError(e -> {});
        return freeService.currencyRate(code, mainCode).doOnError { }
    } //    public Observable<RateInfo> getRates(String[] codes, String mainCode) {

    //        return Observable.fromArray(codes)
    //                .flatMap(code -> service.currencyRate(code + "_" + mainCode).doOnError(e -> {}).toObservable())
    //                .doOnError(e -> {});
    //    }
    companion object {
        private const val API_BASE_URL = "https://free.currconv.com/api/v7/"
    }

    init {
        var gson = GsonBuilder() //                .setDateFormat(DATE_FORMAT)
                .registerTypeAdapter(CurrenciesList::class.java, ListDeserializer())
                .registerTypeAdapter(RateInfo::class.java, RateDeserializer())
                .create()
        val okHttpClient = OkHttpClient.Builder()
                .addInterceptor { chain: Interceptor.Chain ->
                    val request = chain.request()
                    val response = chain.proceed(request)
                    val body = response.body()
                    if (body == null || body.contentLength() == 0L || !response.isSuccessful) {
                        logError(response, "CurrencyListService -> Interceptor")
                    }

                    // todo deal with the issues the way you need to
                    if (response.code() == 500) {
//                            startActivity(
//                                    new Intent(
//                                            ErrorHandlingActivity.this,
//                                            ServerIsBrokenActivity.class
//                                    )
//                            );
                        return@addInterceptor response
                    }
                    response
                }
                .build()
        var retrofit = Retrofit.Builder()
                .baseUrl(API_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .addCallAdapterFactory(RxJava3CallAdapterFactory.createWithScheduler(Schedulers.io()))
                .build()
        service = retrofit.create(CurrencyService::class.java)
        gson = GsonBuilder() //                .setDateFormat(DATE_FORMAT)
                .registerTypeAdapter(RateInfo::class.java, FreeRateDeserializer())
                .create()
        retrofit = Retrofit.Builder()
                .baseUrl("https://api.exchangeratesapi.io/")
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .addCallAdapterFactory(RxJava3CallAdapterFactory.createWithScheduler(Schedulers.io()))
                .build()
        freeService = retrofit.create(FreeCurrencyService::class.java)
    }
}