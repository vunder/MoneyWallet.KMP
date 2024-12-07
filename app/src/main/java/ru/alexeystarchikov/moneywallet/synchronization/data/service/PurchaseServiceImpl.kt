package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.readString
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.*
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.util.concurrent.TimeUnit

@ExperimentalSerializationApi
class PurchaseServiceImpl : PurchaseService {
    private interface BackendPurchaseService {
        @POST("purchase/huawei")
        suspend fun huaweiPurchase(
            @Header("Store") store: String,
            @Header("AuthHeader") authHeader: String,
            @Body model: HuaweiPurchaseModel
        ): DataResponse<HuaweiPurchaseResponse>

        @POST("purchase/google")
        suspend fun googlePurchase(
            @Header("Store") store: String,
            @Header("AuthHeader") authHeader: String,
            @Body model: GooglePurchaseModel
        ): DataResponse<GooglePurchaseResponse>

        @POST("purchase/rustore")
        suspend fun rustorePurchase(
            @Header("Store") store: String,
            @Header("AuthHeader") authHeader: String,
            @Body model: RuStorePurchaseModel
        ): DataResponse<RuStorePurchaseResponse>

        @GET("purchase/license-status")
        suspend fun licenseStatus(@Header("AuthHeader") authHeader: String): DataResponse<LicenseStatusResponse>
    }

    private var service: BackendPurchaseService

    override suspend fun huaweiPurchase(
        authHeader: String,
        model: HuaweiPurchaseModel
    ): DataResponse<HuaweiPurchaseResponse> {
        Log.d(TAG, model.toString())
        return service.huaweiPurchase("huawei", authHeader, model)
    }

    override suspend fun googlePurchase(
        authHeader: String,
        model: GooglePurchaseModel
    ): DataResponse<GooglePurchaseResponse> {
        Log.d(TAG, model.toString())
        return service.googlePurchase("google", authHeader, model)
    }

    override suspend fun rustorePurchase(
        authHeader: String,
        model: RuStorePurchaseModel
    ): DataResponse<RuStorePurchaseResponse> {
        Log.d(TAG, model.toString())
        return service.rustorePurchase("rustore", authHeader, model)
    }

    override suspend fun licenseStatus(authHeader: String): DataResponse<LicenseStatusResponse> =
        try {
            service.licenseStatus(authHeader)
        } catch (ex: Throwable) {
            DataResponse(false, "500", ex.message ?: "error", null)
        }

    init {
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain: Interceptor.Chain ->
                val authHeader = chain.request().header("AuthHeader") ?: ""
                val store = chain.request().header("Store") ?: ""
                val request = chain.request().newBuilder()
                    .removeHeader("Store")
                    .removeHeader("AuthHeader")
                    .addHeader("Authorization", authHeader)
                    .build()
                val response = try {
                    chain.proceed(request)
                } catch (ex: Throwable) {
                    CrashesHelper.logError(ex, "PurchaseServiceImpl.chain.process")
                    return@addInterceptor Response.Builder()
                        .code(200)
                        .protocol(Protocol.HTTP_1_1)
                        .message(ex.message ?: "")
                        .request(request)
                        .body(Json.encodeToString(DataResponse<LicenseStatusResponse>(false, "400", ex.message ?: "Error while sending request. ${ex.javaClass.name}" , null)).toResponseBody())
//                        .body("""{"succeed":false,"statusCode":"400","error":"Error while sending request: ${ex.message}"}""".toResponseBody())
                        .build()
                }
//                val requestJson = request.readBodyString()
                val responseJson = response.body?.readString() ?: ""
                try {
                    when (store) {
                        "huawei" -> json.decodeFromString(
                            serializer<DataResponse<HuaweiPurchaseResponse>>(),
                            responseJson
                        )
                        "google" -> json.decodeFromString(
                            serializer<DataResponse<GooglePurchaseResponse>>(),
                            responseJson
                        )
                        "rustore" -> json.decodeFromString(
                            serializer<DataResponse<RuStorePurchaseResponse>>(),
                            responseJson
                        )
                        else -> {}
                    }
                } catch (e: Exception) {
                    CrashesHelper.logError(
                        response,
                        "PurchaseServiceImpl -> Interceptor:deserialize response",
                        mapOf("store" to store, "responseJson" to responseJson)
                    )
//                    return@addInterceptor Response.Builder()
//                        .code(200)
//                        .request(request)
//                        .protocol(response.protocol)
//                        .message(response.message)
//                        .body("""{"succeed":false,"statusCode":"400","error":"Deserialization error"}""".toResponseBody())
//                        .build()
                }
                return@addInterceptor response
            }
            .build()
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        service = retrofit.create(BackendPurchaseService::class.java)
    }

    companion object {
        private val TAG = PurchaseServiceImpl::class.java.simpleName
        private const val BASE_URL = "https://money-wallet.net/purchase-api/"
//        private const val BASE_URL = "http://192.168.0.206:7000/"
    }
}
