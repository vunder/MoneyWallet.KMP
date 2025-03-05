package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.Serializable

@Serializable
data class UploadProgress(
    val expirationDateTime: String = "",

    val nextExpectedRanges: Array<String> = emptyArray(),
) : ModelBase()
