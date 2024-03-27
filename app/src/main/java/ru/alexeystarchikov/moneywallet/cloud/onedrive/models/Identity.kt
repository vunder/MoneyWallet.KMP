package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Identity(
    @SerialName("displayName")
    var displayName: String? = null,

    /**
     * The Id.
     */
    @SerialName("id")
    var id: String
)
