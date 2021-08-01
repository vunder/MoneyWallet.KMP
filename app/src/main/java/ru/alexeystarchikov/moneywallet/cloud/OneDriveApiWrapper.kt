package ru.alexeystarchikov.moneywallet.cloud

import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.http.*
import ru.alexeystarchikov.moneywallet.cloud.models.Drive
import ru.alexeystarchikov.moneywallet.cloud.models.ItemsWrapper
import ru.alexeystarchikov.moneywallet.cloud.models.Quota
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.readString
import ru.gildor.coroutines.okhttp.await

/**
 * Wraps retrofit and REST calls into user methods
 */
class OneDriveApiWrapper(
    var authHeader: String = ""
) {
    private interface OneDriveRestApi {
        @GET("drive")
        suspend fun getDrive(@Header("AuthHeader") authHeader: String): Drive

        @GET("me/drive/root:{item-path}")
        suspend fun getItemByPath(
            @Header("AuthHeader") authHeader: String,
            @Path("item-path") path: String
        ): ru.alexeystarchikov.moneywallet.cloud.models.Item?

        @POST("me/drive/items/{parent-item-id}/children")
        suspend fun createFolder(
            @Header("AuthHeader") authHeader: String,
            @Path("parent-item-id") parentId: String,
            @Body item: ru.alexeystarchikov.moneywallet.cloud.models.Item
        ): ru.alexeystarchikov.moneywallet.cloud.models.Item

        @POST("me/drive/children")
        suspend fun createRootFolder(
            @Header("AuthHeader") authHeader: String,
            @Body item: ru.alexeystarchikov.moneywallet.cloud.models.Item
        ): ru.alexeystarchikov.moneywallet.cloud.models.Item

//        @GET("drive/items/{item-id}/children")
//        suspend fun listChildren(
//            @Header("AuthHeader") authHeader: String,
//            @Path("item-id") parentId: String
//        ): ItemsWrapper
    }

    private val httpClient: OkHttpClient
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        allowStructuredMapKeys = true
        coerceInputValues = true
        useArrayPolymorphism = true
    }
    private val service: OneDriveRestApi

    suspend fun getQuota(): Quota {
        val drive = service.getDrive(authHeader)
        return drive.quota
    }

    suspend fun getItemByPath(path: String): ru.alexeystarchikov.moneywallet.cloud.models.Item? =
        service.getItemByPath(
            authHeader,
            path
        )

    suspend fun createRootFolder(folderName: String): ru.alexeystarchikov.moneywallet.cloud.models.Item =
        service.createRootFolder(
            authHeader,
            ru.alexeystarchikov.moneywallet.cloud.models.Item(
                name = folderName,
                folder = ru.alexeystarchikov.moneywallet.cloud.models.Folder()
            )
        )

    suspend fun createFolder(
        parentId: String,
        folderName: String
    ): ru.alexeystarchikov.moneywallet.cloud.models.Item =
        service.createFolder(
            authHeader,
            parentId,
            ru.alexeystarchikov.moneywallet.cloud.models.Item(
                name = folderName,
                folder = ru.alexeystarchikov.moneywallet.cloud.models.Folder()
            )
        )

    suspend fun listChildren(parentId: String): ItemsWrapper =
        try {
            val request = Request.Builder()
                .url("https://graph.microsoft.com/v1.0/drive/items/${parentId}/children")
                .addHeader("Authentication", authHeader)
                .get()
                .build()
            val response = httpClient.newCall(request).await()
            val body = response.body?.readString() ?: ""
            val items = json.decodeFromString<ItemsWrapper>(body)
            items
        } catch (error: Throwable) {
            CrashesHelper.logError(error, "OneDriveApiWrapper.listChildren")
            ItemsWrapper()
        }

    private fun debugLog(message: String) {
        Log.d(
            OneDriveApiWrapper::class.java.simpleName,
            "Thread " + Thread.currentThread().name + ": " + message
        )
    }

    init {
        httpClient = OkHttpClient.Builder()
            .addInterceptor { chain: Interceptor.Chain ->
                val authHeader = chain.request().header("AuthHeader")
                    ?: chain.request().header("Authorization")
                    ?: ""
                val request = chain.request().newBuilder()
                    .removeHeader("AuthHeader")
                    .header("Authorization", authHeader)
                    .build()
                debugLog("auth: $authHeader")
                debugLog("url ${request.url}")

                val response = chain.proceed(request)
                debugLog("response code=${response.code} message=${response.message}")
                if (!response.isSuccessful)
                    CrashesHelper.logError(response, "OneDriveClientWrapper.request")

                if (response.code == 404) {
                    return@addInterceptor okhttp3.Response.Builder()
                        .code(200)
                        .request(request)
                        .protocol(response.protocol)
                        .message(response.message)
                        .body(response.body)
                        .build()
                }

                return@addInterceptor response
            }
            .build()
        val retrofit = Retrofit.Builder()
            .baseUrl("https://graph.microsoft.com/v1.0/")
            .client(httpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        service = retrofit.create(OneDriveRestApi::class.java)
    }
}
