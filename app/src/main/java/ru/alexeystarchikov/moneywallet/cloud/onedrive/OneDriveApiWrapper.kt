package ru.alexeystarchikov.moneywallet.cloud.onedrive

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.appendPathSegments
import io.ktor.http.contentType
import io.ktor.utils.io.ByteReadChannel
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageUploader
import ru.alexeystarchikov.moneywallet.cloud.models.QuotaInfo
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.cloud.models.UploadUrl
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.Drive
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.UploadProgress
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.UploadSession
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper

/**
 * Wraps retrofit and REST calls into user methods
 */
class OneDriveApiWrapper(
    private val authHeader: String = "",
    private val client: HttpClient
) : CloudStorageUploader {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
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

                else -> if (!response.isSuccessful)
                    CrashesHelper.logError(response, "OneDriveClientWrapper.request")
            }

            return@addInterceptor response
        }
        .build()

    override suspend fun getQuota(): QuotaInfo {
        val drive = client.get(HttpRoutes.DRIVE) {
            headers.append(HttpHeaders.Authorization, authHeader)
        }.body<Drive>()
        return QuotaInfo(drive.quota.total, drive.quota.used)
    }

    override suspend fun createFolder(path: String) {
        // Do not need to implement
        // File upload will create a folder
    }

    override suspend fun createUploadSession(path: String, filename: String): UploadUrl {
        val session = client.post(HttpRoutes.ME_DRIVE_ROOT) {
            url {
                appendPathSegments("${path.trimStart('/')}/$filename", encodeSlash = false)
                appendPathSegments(":/createUploadSession")
            }
            headers.append(HttpHeaders.Authorization, authHeader)
            contentType(ContentType.Application.Json)
            setBody(
                """{
  "item": {
    "@microsoft.graph.conflictBehavior": "rename",
    "name": "$filename"
  }
}"""
            )
        }.body<UploadSession>()
        return UploadUrl(session.uploadUrl)
    }

    override suspend fun uploadBytesToSession(
        sessionUrl: String,
        content: ByteArray,
        offset: Int,
        byteCount: Int,
        totalCount: Int
    ): UploadResult {
        val response = client.put(sessionUrl) {
            headers.append(HttpHeaders.Authorization, authHeader)
            headers.append(HttpHeaders.ContentLength, byteCount.toString())
            headers.append(
                HttpHeaders.ContentRange,
                "bytes $offset-${offset + byteCount - 1}/$totalCount"
            )
            setBody(ByteReadChannel(content, 0, byteCount))
        }

        when (response.status.value) {
            416 -> {
                // Part upload error
                // The uploaded fragment has already been received
                // Sending request to get session information
                val currentProgress = client.get(sessionUrl) {
                    headers.append(HttpHeaders.Authorization, authHeader)
                }.body<UploadProgress>()
                return UploadResult(currentProgress.nextExpectedRanges)
            }
            202 -> {
                // Upload progress
                val progress = response.body<UploadProgress>()
                    return UploadResult(progress.nextExpectedRanges)
            }
            201 -> {
                // Upload finished
                return UploadResult(emptyArray())
            }
            else -> {
                CrashesHelper.logError(response, "OneDrive.uploadBytesToSession")

                val result = response.body<UploadProgress>()
                throw Throwable(result.error?.message ?: "upload error")
            }
        }
    }

    override suspend fun cancelUploadSession(sessionUrl: String): Boolean {
        val response = client.delete(sessionUrl) {
            headers.append(HttpHeaders.Authorization, authHeader)
        }
        return response.status.value == 204
    }
}
