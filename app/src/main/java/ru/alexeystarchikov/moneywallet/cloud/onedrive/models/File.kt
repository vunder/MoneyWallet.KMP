package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class File(
    @SerialName("@odata.type")
    val type: String? = null,

    @SerialName("mimeType")
    val mimeType: String? = null
)
