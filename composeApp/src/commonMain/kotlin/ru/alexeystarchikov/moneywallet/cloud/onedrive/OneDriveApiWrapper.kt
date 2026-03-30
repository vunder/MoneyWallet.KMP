package ru.alexeystarchikov.moneywallet.cloud.onedrive

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageUploader
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.cloud.models.QuotaInfo
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.cloud.models.UploadUrl
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.Drive
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.UploadProgress
import ru.alexeystarchikov.moneywallet.cloud.onedrive.models.UploadSession

/**
 * Wraps Ktor and REST calls into user methods
 */
class OneDriveApiWrapper(
    private val authHeader: String = "",
    private val client: HttpClient,
    private val json: Json,
    private val crashLogger: CrashLogger
) : CloudStorageUploader {
    override suspend fun getQuota(): QuotaInfo {
        val drive = client.get(HttpRoutes.DRIVE) {
            headers.append(HttpHeaders.Authorization, authHeader)
        }.body<Drive>()
        return QuotaInfo(drive.quota?.total ?: 0, drive.quota?.used ?: 0)
    }

    override suspend fun createFolder(path: String) {
        // Do not need to implement
        // File upload will create a folder
    }

    override suspend fun createUploadSession(path: String, filename: String): UploadUrl {
        val session = client.post(HttpRoutes.ME_DRIVE_ROOT + "${path.trimStart('/')}/$filename" + ":/createUploadSession") {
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
            // These PUT requests do not require authorization
//            headers.append(HttpHeaders.Authorization, authHeader)
            headers.append(HttpHeaders.ContentLength, byteCount.toString())
            headers.append(
                HttpHeaders.ContentRange,
                "bytes $offset-${(offset + byteCount - 1).coerceAtLeast(offset)}/$totalCount"
            )
//            setBody(ByteReadChannel(content, 0, byteCount))
            setBody(object : OutgoingContent.ByteArrayContent() {
                override val contentType = ContentType.Application.OctetStream
                override val contentLength = byteCount.toLong()
                override fun bytes() =
                    if (content.size == byteCount)
                        content
                    else
                        content.copyOfRange(0, byteCount)
            })
        }

        when (response.status.value) {
            401 -> throw UnauthorizedException(response.bodyAsText())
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
                val bodyText = response.bodyAsText()
                try {
                    val progress = json.decodeFromString<UploadProgress>(bodyText)
                    return UploadResult(progress.nextExpectedRanges)
                } catch (ex: Throwable) {
                    crashLogger.logError(
                        ex,
                        "uploadBytesToSession",
                        mutableMapOf("body" to bodyText)
                    )
                    throw ex
                }
            }

            201 -> {
                // Upload finished
                return UploadResult(emptyArray())
            }

            else -> {
                crashLogger.logError(response, "OneDrive.uploadBytesToSession")

                if (response.contentType() == ContentType.Application.Json) {
                    val result = response.body<UploadProgress>()
                    throw Throwable(result.error?.message ?: "upload error")
                } else {
                    throw Throwable(response.readRawBytes().decodeToString())
                }
            }
        }
    }

    override suspend fun cancelUploadSession(sessionUrl: String): Boolean {
        try {
            val response = client.delete(sessionUrl) {
//            headers.append(HttpHeaders.Authorization, authHeader)
            }
            return response.status.value == 204
        } catch (ex: Throwable) {
            crashLogger.logError(ex, "OneDriveApiWrapper.cancelUploadSession")
            return false
        }
    }
}
