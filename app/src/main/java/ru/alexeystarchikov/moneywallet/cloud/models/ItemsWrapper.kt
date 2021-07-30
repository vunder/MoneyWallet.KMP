package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ItemsWrapper(
    @SerialName("@odata.context")
    var context: String,

    @SerialName("@odata.count")
    var count: Int,

    @SerialName("value")
    var value: List<Item>
)
