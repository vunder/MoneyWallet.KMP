package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Identity(
    @SerialName("displayName")
    var displayName: String,

    /**
     * The Id.
     */
    @SerialName("id")
    var id: String
)
