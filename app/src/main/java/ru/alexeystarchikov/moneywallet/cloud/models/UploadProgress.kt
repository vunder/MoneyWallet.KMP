package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UploadProgress(
    @SerialName("expirationDateTime")
    val expirationDateTime: String = "",

    @SerialName("nextExpectedRanges")
    val nextExpectedRanges: Array<String> = emptyArray()
) : ModelBase()
