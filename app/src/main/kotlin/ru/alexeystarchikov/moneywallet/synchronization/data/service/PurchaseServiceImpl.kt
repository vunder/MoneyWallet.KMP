package ru.alexeystarchikov.moneywallet.synchronization.data.service

import android.util.Log
import com.google.gson.GsonBuilder
import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.*
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService

class PurchaseServiceImpl : PurchaseService {
    private interface BackendPurchaseService {
        @POST("purchase/huawei")
        suspend fun huaweiPurchase(@Header("AuthHeader") authHeader: String, @Body model: HuaweiPurchaseModel): DataResponse<HuaweiPurchaseResponse>

        @POST("purchase/google")
        suspend fun googlePurchase(@Header("AuthHeader") authHeader: String, @Body model: GooglePurchaseModel): DataResponse<GooglePurchaseResponse>

        @GET("purchase/license-status")
        suspend fun licenseStatus(@Header("AuthHeader") authHeader: String): DataResponse<LicenseStatusResponse>
    }

    private var service: BackendPurchaseService

    override suspend fun huaweiPurchase(authHeader: String, purchaseData: String, purchaseSignature: String, isFree: Boolean): DataResponse<HuaweiPurchaseResponse> {
        val payload = "{\"purchaseData\": \"$purchaseData\", \"dataSignature\": \"$purchaseSignature\", \"isFree\": \"${if (isFree) "true" else "false"}\"}"
        Log.d(TAG, payload)
        return service.huaweiPurchase(authHeader, HuaweiPurchaseModel(purchaseData, purchaseSignature, isFree))
    }

    override suspend fun googlePurchase(authHeader: String, orderId: String, isAutoRenewal: Boolean, purchaseToken: String, signature: String, sku: String, purchaseTime: Long, originJson: String, purchaseState: Int, developerPayload: String): DataResponse<GooglePurchaseResponse> {
        val payload = "{\"orderId\": \"$orderId\", \"isAutoRenewal\": \"${if (isAutoRenewal) "true" else "false"}\", \"purchaseToken\": \"$purchaseToken\", \"signature\": \"$signature\", \"sku\": \"$sku\", \"purchaseTime\": \"$purchaseTime\", \"originJson\": \"$originJson\", \"purchaseState\": \"$purchaseState\", \"developerPayload\": \"$developerPayload\"}"
        Log.d(TAG, payload)
        return service.googlePurchase(authHeader, GooglePurchaseModel(orderId, isAutoRenewal, purchaseToken, signature, sku, purchaseTime, originJson, purchaseState, developerPayload))
    }

    override suspend fun licenseStatus(authHeader: String): DataResponse<LicenseStatusResponse> =
            service.licenseStatus(authHeader)

    init {
        val gson = GsonBuilder()
                .create()
        val okHttpClient = OkHttpClient.Builder()
                .addInterceptor { chain: Interceptor.Chain ->
                    val authHeader = chain.request().header("AuthHeader") ?: ""
                    val request = chain.request().newBuilder()
                            .removeHeader("Token")
                            .addHeader("Authorization", authHeader)
                            .build()
                    val response = chain.proceed(request)
                    if (!response.isSuccessful) {
                        return@addInterceptor response.newBuilder()
                                .code(200)
                                .body(ResponseBody.create(MediaType.parse("application/json"), "{ \"succeed\": \"false\", \"statusCode\": \"${response.code()}\", \"error\": \"Request error ${response.code()}\"}"))
                                .build()
                    }
                    return@addInterceptor response
                }
                .build()
        val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
        service = retrofit.create(BackendPurchaseService::class.java)
    }

    companion object {
        private val TAG = PurchaseServiceImpl::class.java.simpleName
        private const val BASE_URL = "https://money-wallet.net/purchase-api/"
    }
}
