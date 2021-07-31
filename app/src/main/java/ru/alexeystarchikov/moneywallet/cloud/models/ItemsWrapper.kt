package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ItemsWrapper(
    @SerialName("@odata.context")
    val context: String,

    @SerialName("@odata.count")
    val count: Int,

    @SerialName("value")
    var value: List<Item>,

    @SerialName("@odata.nextLink")
    val nextLink: String?
)
