package ru.alexeystarchikov.moneywallet.cloud.yandex

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.http.isSuccess
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.cloud.CloudStorageUploader
import ru.alexeystarchikov.moneywallet.cloud.UnauthorizedException
import ru.alexeystarchikov.moneywallet.cloud.models.QuotaInfo
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.cloud.models.UploadUrl
import ru.alexeystarchikov.moneywallet.cloud.yandex.models.DiskInfo
import ru.alexeystarchikov.moneywallet.cloud.yandex.models.FileUploadResponse

/**
 * Wraps Ktor and REST calls into user methods
 */
class YandexDiskApiWrapper(
    private val authHeader: String = "",
    private val client: HttpClient,
    private val crashLogger: CrashLogger
) : CloudStorageUploader {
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
            client.put(HttpRoutes.RESOURCES) {
                url {
                    parameter(
                        "path",
                        buildString {
                            if (isRoot)
                                append('/')
                            append(pathItems.take(i).joinToString("/"))
                        }
                    )
                }
                headers.append(HttpHeaders.Authorization, authHeader)
            }
        }
    }

    override suspend fun createUploadSession(path: String, filename: String): UploadUrl {
        val session = client.get(HttpRoutes.UPLOAD) {
            url {
                parameter("path", "$path/$filename")
                parameter("overwrite", true)
            }
            headers.append(HttpHeaders.Authorization, authHeader)
        }.body<FileUploadResponse>()

        return UploadUrl(session.url)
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

        if (!response.status.isSuccess()) {
            crashLogger.logError(response, "YandexDisk.uploadBytesToSession")
            if (response.status.value == 401)
                throw UnauthorizedException(response.bodyAsText())
            throw Throwable(response.status.description + "\n" + response.bodyAsText())
        }

        return UploadResult(emptyArray())
    }

    override suspend fun cancelUploadSession(sessionUrl: String): Boolean {
//        val response = service.deleteUploadSession(sessionUrl)
//        return response.code() == 204
        return false
    }
}
