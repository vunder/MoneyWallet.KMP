package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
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
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

@ExperimentalSerializationApi
class PurchaseServiceImpl : PurchaseService {
    private interface BackendPurchaseService {
        @POST("purchase/huawei")
        suspend fun huaweiPurchase(
            @Header("AuthHeader") authHeader: String,
            @Body model: HuaweiPurchaseModel
        ): DataResponse<HuaweiPurchaseResponse>

        @POST("purchase/google")
        suspend fun googlePurchase(
            @Header("AuthHeader") authHeader: String,
            @Body model: GooglePurchaseModel
        ): DataResponse<GooglePurchaseResponse>

        @GET("purchase/license-status")
        suspend fun licenseStatus(@Header("AuthHeader") authHeader: String): DataResponse<LicenseStatusResponse>
    }

    private var service: BackendPurchaseService

    override suspend fun huaweiPurchase(
        authHeader: String,
        model: HuaweiPurchaseModel
    ): DataResponse<HuaweiPurchaseResponse> {
        Log.d(TAG, model.toString())
        return service.huaweiPurchase(authHeader, model)
    }

    override suspend fun googlePurchase(
        authHeader: String,
        model: GooglePurchaseModel
    ): DataResponse<GooglePurchaseResponse> {
        Log.d(TAG, model.toString())
        return service.googlePurchase(authHeader, model)
    }

    override suspend fun licenseStatus(authHeader: String): DataResponse<LicenseStatusResponse> =
        try {
            service.licenseStatus(authHeader)
        } catch (exception: SocketTimeoutException) {
            DataResponse(false, "408", "Request timeout error ${exception.message}", null)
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
                val request = chain.request().newBuilder()
                    .removeHeader("AuthHeader")
                    .addHeader("Authorization", authHeader)
                    .build()
                val response = chain.proceed(request)
                if (!response.isSuccessful) {
                    return@addInterceptor response.newBuilder()
                        .code(200)
                        .body(
                            """"{
                                "succeed": "false",
                                "statusCode": "${response.code}",
                                "error": "Request error ${response.code}"
                                }""".trimMargin().toResponseBody(
                                "application/json".toMediaType()
                            )
                        )
                        .build()
                }
                if (response.body != null && !response.body!!.readString().contains("""data""")) {
                    CrashesHelper.logError(
                        response,
                        "PurchaseServiceImpl.addInterceptor",
                        mutableMapOf("Explanation" to "Possible wrong response")
                    )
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
