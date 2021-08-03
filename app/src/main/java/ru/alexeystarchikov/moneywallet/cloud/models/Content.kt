package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Content(
    @SerialName("@odata.type")
    val type: String? = null
)
