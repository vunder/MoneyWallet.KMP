package ru.alexeystarchikov.moneywallet.cloud

import ru.alexeystarchikov.moneywallet.cloud.models.QuotaInfo
import ru.alexeystarchikov.moneywallet.cloud.models.UploadResult
import ru.alexeystarchikov.moneywallet.cloud.models.UploadUrl

/**
 * Upload files to cloud
 */
interface CloudStorageUploader {
    suspend fun getQuota(): QuotaInfo
    suspend fun createFolder(path: String)
    suspend fun createUploadSession(path: String, filename: String): UploadUrl
    suspend fun uploadBytesToSession(
        sessionUrl: String,
        content: ByteArray,
        offset: Int,
        byteCount: Int,
        totalCount: Int
    ): UploadResult
    suspend fun cancelUploadSession(sessionUrl: String): Boolean
}
