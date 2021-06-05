package ru.alexeystarchikov.moneywallet.synchronization.data.service

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import ru.alexeystarchikov.moneywallet.dotmim.sync.web.client.*
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataInformation
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataRequest
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncService
import java.util.*
import java.util.concurrent.TimeUnit

class SyncServiceImpl : SyncService {
    private interface SyncServiceInternal {
        @POST("sync/user-data")
        suspend fun getUserData(
            @Header("AuthHeader")
            authHeader: String,

            @Body
            model: UserDataRequest
        ): UserDataInformation
    }

    private val okHttpClient: OkHttpClient
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val serviceAddress: String = "https://money-wallet.net/sync-api/"
//    privtae val serviceAddress: String = "http://192.168.0.206:6000/"

    private var service: SyncServiceInternal

    override suspend fun getUserData(authHeader: String, scopeId: UUID?): UserDataInformation =
        service.getUserData(authHeader, UserDataRequest(scopeId))

    init {
        okHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(300, TimeUnit.SECONDS)
            .addInterceptor { chain: Interceptor.Chain ->
                val authHeader = chain.request().header("AuthHeader") ?: ""
                val request = chain.request().newBuilder()
                    .removeHeader("AuthHeader")
                    .addHeader("Authorization", authHeader)
                    .build()

                val response = chain.proceed(request)
                if (!response.isSuccessful)
                    CrashesHelper.logError(response, "SyncServiceImpl.request")

                return@addInterceptor response
            }
            .build()
        val retrofit = Retrofit.Builder()
            .baseUrl(serviceAddress)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        service = retrofit.create(SyncServiceInternal::class.java)
    }
}
