package ru.alexeystarchikov.moneywallet.services.currency

import android.annotation.SuppressLint
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.*
import kotlin.coroutines.cancellation.CancellationException

class ExchangeRateService {
    object DateSerializer : KSerializer<Date> {
        private const val dateFormat = "yyyy-MM-dd'T'HH:mm:ss"

        private val gmtTimeZone = TimeZone.getTimeZone("GMT")

        @SuppressLint("SimpleDateFormat")
        private val simpleDateFormat = SimpleDateFormat(dateFormat).apply { timeZone = gmtTimeZone }

        override val descriptor = PrimitiveSerialDescriptor("Date", PrimitiveKind.STRING)
        override fun serialize(encoder: Encoder, value: Date) =
            encoder.encodeString(simpleDateFormat.format(value))

        override fun deserialize(decoder: Decoder): Date =
            simpleDateFormat.parse(decoder.decodeString()) ?: Date()
    }

    @Serializable
    internal data class ApiResult(
        @SerialName("currencyCode")
        val code: String = "",
        @SerialName("baseCode")
        val mainCode: String = "",
        @SerialName("rate")
        val rate: Double = 0.0,
        @SerialName("dateTime")
        @Serializable(DateSerializer::class)
        val date: Date = Date()
    )

    private interface CurrencyService {
        @GET("currency/{source}/{dest}")
        suspend fun getCurrencyRateAsync(
            @Path("source") source: String,
            @Path("dest") dest: String
        ): ApiResult?
    }

    private var service: CurrencyService

    suspend fun get(source: String, dest: String): CurrencyRateInfo? {
        val apiResult = try {
            service.getCurrencyRateAsync(dest, source)
        } catch (error: Exception) {
            if (error !is CancellationException && error !is UnknownHostException
                && error !is SocketTimeoutException
                && error !is ConnectException
            )
                CrashesHelper.logError(error, "ExchangeRateService.get")
            null
        }

        if (apiResult == null || apiResult.code.isEmpty() || apiResult.date > Date())
            return null

        return CurrencyRateInfo(
            code = apiResult.mainCode,
            mainCode = apiResult.code,
            rate = apiResult.rate,
            updateTime = apiResult.date.time
        )
    }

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
                        .body("""{"results":{}}""".toResponseBody())
                        .build()
                }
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
        private const val API_BASE_URL = "https://money-wallet.net/currencies-api/"
    }
}
