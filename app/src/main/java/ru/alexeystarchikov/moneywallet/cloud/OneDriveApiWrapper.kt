package ru.alexeystarchikov.moneywallet.cloud

import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.http.*
import ru.alexeystarchikov.moneywallet.cloud.models.Drive
import ru.alexeystarchikov.moneywallet.cloud.models.ItemsWrapper
import ru.alexeystarchikov.moneywallet.cloud.models.Quota
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.readByteArray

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

        @GET("drive/items/{item-id}/children")
        suspend fun listChildren(
            @Header("AuthHeader") authHeader: String,
            @Path("item-id") parentId: String
        ): ItemsWrapper

        @GET
        suspend fun listChildrenNext(
            @Header("AuthHeader") authHeader: String,
            @Url nextList: String
        ): ItemsWrapper

        @DELETE("me/drive/items/{item-id}")
        suspend fun deleteItem(
            @Header("AuthHeader") authHeader: String,
            @Path("item-id") itemId: String
        ): retrofit2.Response<ResponseBody>

        @PUT("me/drive/items/{parent-id}:/{filename}:/content")
        suspend fun upload(
            @Header("AuthHeader") authHeader: String,
            @Path("parent-id") parentId: String,
            @Path("filename") filename: String,
            @Body content: RequestBody
        ): ru.alexeystarchikov.moneywallet.cloud.models.Item?

        @GET("me/drive/items/{item-id}/content")
        suspend fun getContent(
            @Header("AuthHeader") authHeader: String,
            @Path("item-id") itemId: String
        ): retrofit2.Response<ResponseBody>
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

    suspend fun listChildren(parentId: String): List<ru.alexeystarchikov.moneywallet.cloud.models.Item> {
        val items = service.listChildren(authHeader, parentId)
        val result = items.value.toMutableList()
        var nextLink = items.nextLink
        while (!nextLink.isNullOrBlank()) {
            val nextItems = service.listChildrenNext(authHeader, nextLink)
            result.addAll(nextItems.value)
            nextLink = nextItems.nextLink
        }
        return result
    }

    suspend fun deleteItem(itemId: String): Boolean {
        val response = service.deleteItem(authHeader, itemId)
        return response.code() == 204
    }

    suspend fun upload(
        parentId: String,
        filename: String,
        content: String
    ): ru.alexeystarchikov.moneywallet.cloud.models.Item? =
        service.upload(authHeader, parentId, filename, content.toRequestBody("text/plain".toMediaType()))

    suspend fun upload(
        parentId: String,
        filename: String,
        content: ByteArray
    ): ru.alexeystarchikov.moneywallet.cloud.models.Item? =
        service.upload(authHeader, parentId, filename, content.toRequestBody())

    suspend fun getContent(itemId: String): ByteArray? {
        val response = service.getContent(authHeader, itemId)
        if (!response.isSuccessful)
            return null
        return response.body()?.readByteArray()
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
                    return@addInterceptor Response.Builder()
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
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        service = retrofit.create(OneDriveRestApi::class.java)
    }

    companion object {
        private const val BASE_URL = "https://graph.microsoft.com/v1.0/"
    }
}
