package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Folder(
    @SerialName("childCount")
    var childCount: Int? = null,

    @SerialName("@odata.type")
    val type: String? = null
)
