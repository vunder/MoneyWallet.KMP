package ru.alexeystarchikov.moneywallet.cloud.onedrive

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Url
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageUploader
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.cloud.models.QuotaInfo
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.cloud.models.UploadUrl
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.Drive
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.Folder
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.Item
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.ItemsWrapper
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.UploadProgress
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.UploadSession
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.readByteArray
import ru.alexeystarchikov.moneywallet.helpers.readString

/**
 * Wraps retrofit and REST calls into user methods
 */
class OneDriveApiWrapper(
    var authHeader: String = ""
): CloudStorageUploader {
    private interface OneDriveRestApi {
        @GET("drive")
        suspend fun getDrive(@Header("AuthHeader") authHeader: String): Drive

        @GET("me/drive/root:{item-path}")
        suspend fun getItemByPath(
            @Header("AuthHeader") authHeader: String,
            @Path("item-path") path: String
        ): Item?

        @POST("me/drive/items/{parent-item-id}/children")
        suspend fun createFolder(
            @Header("AuthHeader") authHeader: String,
            @Path("parent-item-id") parentId: String,
            @Body item: Item
        ): Item

        @POST("me/drive/children")
        suspend fun createRootFolder(
            @Header("AuthHeader") authHeader: String,
            @Body item: Item
        ): Item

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
        ): Item?

        @GET("me/drive/items/{item-id}/content")
        suspend fun getContent(
            @Header("AuthHeader") authHeader: String,
            @Path("item-id") itemId: String
        ): retrofit2.Response<ResponseBody>

        @POST("drive/root:/{item-path}:/createUploadSession")
        suspend fun createUploadSession(
            @Header("AuthHeader") authHeader: String,
            @Path("item-path") path: String,
            @Body content: RequestBody
        ): UploadSession

        @PUT
        suspend fun uploadBytesToSession(
            @Header("AuthHeader") authHeader: String,
            @Url sessionUrl: String,
            @Header("Content-Length") byteCount: Int,
            @Header("Content-Range") range: String,
            @Body content: RequestBody
        ): UploadProgress

        @DELETE
        suspend fun deleteUploadSession(@Url sessionUrl: String): retrofit2.Response<ResponseBody>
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

    override suspend fun getQuota(): QuotaInfo {
        val drive = service.getDrive(authHeader)
        return QuotaInfo(drive.quota.total, drive.quota.used)
    }

    suspend fun getItemByPath(path: String): Item? =
        service.getItemByPath(
            authHeader,
            path
        )?.let {
            return if (it.eTag == "<not exists>") null else it
        }

    suspend fun createRootFolder(folderName: String): Item =
        service.createRootFolder(
            authHeader,
            Item(
                name = folderName,
                folder = Folder()
            )
        )

    suspend fun createFolder(
        parentId: String,
        folderName: String
    ): Item =
        service.createFolder(
            authHeader,
            parentId,
            Item(
                name = folderName,
                folder = Folder()
            )
        )

    suspend fun listChildren(parentId: String): List<Item> {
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
    ): Item? =
        service.upload(
            authHeader,
            parentId,
            filename,
            content.toRequestBody("text/plain".toMediaType())
        )

    suspend fun upload(
        parentId: String,
        filename: String,
        content: ByteArray
    ): Item? =
        service.upload(authHeader, parentId, filename, content.toRequestBody())

    suspend fun getContent(itemId: String): ByteArray? {
        val response = service.getContent(authHeader, itemId)
        if (!response.isSuccessful)
            return null
        return response.body()?.readByteArray()
    }

    override suspend fun createUploadSession(path: String, filename: String): UploadUrl {
        val session = service.createUploadSession(
            authHeader,
            "$path/$filename",
            ("{\n" +
                    "  \"item\": {\n" +
                    "    \"@odata.type\": \"microsoft.graph.driveItemUploadableProperties\",\n" +
                    "    \"@microsoft.graph.conflictBehavior\": \"rename\",\n" +
                    "    \"name\": \"$filename\"\n" +
                    "  }\n" +
                    "}").toRequestBody("application/json".toMediaType())
        )
        return UploadUrl(session.uploadUrl)
    }

    override suspend fun uploadBytesToSession(
        sessionUrl: String,
        content: ByteArray,
        offset: Int,
        byteCount: Int,
        totalCount: Int
    ): UploadResult {
        val progress = service.uploadBytesToSession(
            authHeader,
            sessionUrl,
            byteCount,
            "bytes $offset-${offset + byteCount - 1}/$totalCount",
            content.toRequestBody(offset = 0, byteCount = byteCount)
        )
        return UploadResult(progress.nextExpectedRanges)
    }

    override suspend fun cancelUploadSession(sessionUrl: String): Boolean {
        val response = service.deleteUploadSession(sessionUrl)
        return response.code() == 204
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

                val response = chain.proceed(request)

                when (response.code) {
                    404 -> return@addInterceptor Response.Builder()
                        .code(200)
                        .request(request)
                        .protocol(response.protocol)
                        .message(response.message)
                        .body("{ eTag: \"<not exists>\", name: \"\"}".toResponseBody())
                        .build()

                    401 -> throw UnauthorizedException()

                    416 -> {
                        // Part upload error
                        // The uploaded fragment has already been received
                        // Sending request to get session information
                        response.close()
                        val sessionInfoRequest = chain.request().newBuilder()
                            .removeHeader("AuthHeader")
                            .header("Authorization", authHeader)
                            .get()
                            .build()

                        return@addInterceptor chain.proceed(sessionInfoRequest)
                    }

                    else -> if (!response.isSuccessful)
                        CrashesHelper.logError(response, "OneDriveClientWrapper.request")
                }

                if (request.url.encodedPath.endsWith("/drive", ignoreCase = true)) {
                    val responseJson = response.body?.readString() ?: ""
                    com.microsoft.appcenter.analytics.Analytics.trackEvent("drive", mapOf("response" to responseJson))
                    try {
                        json.decodeFromString(serializer<Drive>(), responseJson)
                    } catch (e: Exception) {
                        CrashesHelper.logError(
                            response,
                            "OneDriveClientWrapper -> Interceptor:deserialize drive response",
                            mapOf("responseJson" to responseJson)
                        )
                    }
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
