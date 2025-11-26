package ru.alexeystarchikov.moneywallet.cloud.yandex.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FileUploadResponse(
    @SerialName("operation_id")
    val operationId: String,

    @SerialName("href")
    val url: String,

    @SerialName("method")
    val method: String,

    @SerialName("templated")
    val templated: Boolean
)
