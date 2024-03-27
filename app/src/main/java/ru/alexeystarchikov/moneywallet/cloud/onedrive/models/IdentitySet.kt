package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IdentitySet(
    @SerialName("application")
    var application: Identity? = null,

    /**
     * The Device.
     */
    @SerialName("device")
    var device: Identity? = null,

    /**
     * The User.
     */
    @SerialName("user")
    var user: Identity
)
