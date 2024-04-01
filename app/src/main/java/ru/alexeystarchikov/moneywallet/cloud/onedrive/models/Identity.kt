package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Identity(
    @SerialName("displayName")
    val displayName: String? = null,

    /**
     * The Id.
     */
    @SerialName("id")
    val id: String? = null,

    @SerialName("email")
    val email: String? = null
)
