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
    val value: List<Item> = emptyList(),

    @SerialName("@odata.nextLink")
    var nextLink: String? = null
) : ModelBase()
