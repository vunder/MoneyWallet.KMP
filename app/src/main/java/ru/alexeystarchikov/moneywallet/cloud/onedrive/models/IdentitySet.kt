package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IdentitySet(
    @SerialName("application")
    val application: Identity? = null,

    /**
     * The Device.
     */
    @SerialName("device")
    val device: Identity? = null,

    /**
     * The User.
     */
    @SerialName("user")
    val user: Identity? = null
)
