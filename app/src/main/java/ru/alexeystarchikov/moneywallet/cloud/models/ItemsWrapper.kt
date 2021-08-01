package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ItemsWrapper(
    @SerialName("@odata.context")
    val context: String = "",

    @SerialName("@odata.count")
    val count: Int = 0,

    @SerialName("value")
    var value: List<Item> = emptyList(),

    @SerialName("@odata.nextLink")
    val nextLink: String? = null
)
