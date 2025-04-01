package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UploadSession(
    @SerialName("uploadUrl")
    val uploadUrl: String = "",

    @SerialName("expirationDateTime")
    val expirationDateTime: String = ""
)
