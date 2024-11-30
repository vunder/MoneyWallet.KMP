package ru.alexeystarchikov.moneywallet.cloud.yandex

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.url
import io.ktor.http.HttpHeaders
import kotlinx.serialization.json.Json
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
import retrofit2.http.PUT
import retrofit2.http.Query
import retrofit2.http.Url
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageUploader
import ru.alexeystarchikov.moneywallet.cloud.models.QuotaInfo
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.cloud.models.UploadUrl
import ru.alexeystarchikov.moneywallet.cloud.yandex.models.DiskInfo
import ru.alexeystarchikov.moneywallet.cloud.yandex.models.FileUploadResponse
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper

/**
 * Wraps retrofit and REST calls into user methods
 */
class YandexDiskApiWrapper(
    private val authHeader: String = "",
    private val client: HttpClient
) : CloudStorageUploader {
    private interface YandexDiskRestApi {
        @GET("disk/")
        suspend fun getDisk(@Header("AuthHeader") authHeader: String): DiskInfo

        @PUT("disk/resources")
        suspend fun createFolder(
            @Header("AuthHeader") authHeader: String,
            @Query("path") path: String,
        ): retrofit2.Response<ResponseBody>

        @GET("disk/resources/upload?overwrite=true")
        suspend fun createUploadSession(
            @Header("AuthHeader") authHeader: String,
            @Query("path") path: String,
        ): FileUploadResponse

        @PUT
        suspend fun uploadBytesToSession(
            @Url sessionUrl: String,
            @Header("Content-Length") byteCount: Int,
            @Header("Content-Range") range: String,
            @Body content: RequestBody
        ): retrofit2.Response<ResponseBody>

        @DELETE
        suspend fun deleteUploadSession(@Url sessionUrl: String): retrofit2.Response<ResponseBody>
    }

    private val httpClient = OkHttpClient.Builder()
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

                412 -> {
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

                409 -> {
                    // Folder already exists
                }

                else -> if (!response.isSuccessful) {
                    val props = if (response.code == 401)
                        mutableMapOf("authHeader" to authHeader)
                    else
                        mutableMapOf()
                    CrashesHelper.logError(response, "YandexDiskApiWrapper.request", props)
                }
            }

            return@addInterceptor response
        }
        .build()
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        allowStructuredMapKeys = true
        coerceInputValues = true
        useArrayPolymorphism = true
    }
    private val service: YandexDiskRestApi

    override suspend fun getQuota(): QuotaInfo {
        val disk = client.get(HttpRoutes.DISK) {
            headers.append(HttpHeaders.Authorization, authHeader)
        }.body<DiskInfo>()
        return QuotaInfo(disk.totalSpace, disk.usedSpace)
    }

    override suspend fun createFolder(path: String) {
        val pathItems = path.split('/').filter { it.isNotEmpty() }
        val isRoot = path.startsWith('/')
        for (i in 1..pathItems.size) {
            service.createFolder(
                authHeader = authHeader,
                path = buildString {
                    if (isRoot)
                        append('/')
                    append(pathItems.take(i).joinToString("/"))
                }
            )
        }
    }

    override suspend fun createUploadSession(path: String, filename: String): UploadUrl {
        val session = service.createUploadSession(
            authHeader,
            "$path/$filename"
        )
        return UploadUrl(session.url)
    }

    override suspend fun uploadBytesToSession(
        sessionUrl: String,
        content: ByteArray,
        offset: Int,
        byteCount: Int,
        totalCount: Int
    ): UploadResult {
        /*val result =*/ service.uploadBytesToSession(
            sessionUrl,
            byteCount,
            "bytes $offset-${offset + byteCount - 1}/$totalCount",
            content.toRequestBody(offset = 0, byteCount = byteCount)
        )
        return UploadResult(emptyArray())
    }

    override suspend fun cancelUploadSession(sessionUrl: String): Boolean {
//        val response = service.deleteUploadSession(sessionUrl)
//        return response.code() == 204
        return false
    }

    init {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        service = retrofit.create(YandexDiskRestApi::class.java)
    }

    companion object {
        private const val BASE_URL = "https://cloud-api.yandex.net/v1/"
    }
}
