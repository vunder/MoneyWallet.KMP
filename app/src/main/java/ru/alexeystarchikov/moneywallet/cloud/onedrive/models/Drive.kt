package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Drive(
    @SerialName("id")
    var id: String = "",

    /**
     * The Drive Type.
     */
    @SerialName("driveType")
    var driveType: String = "",

    /**
     * The Owner.
     */
    @SerialName("owner")
    var owner: IdentitySet? = null,

    /**
     * The Quota.
     */
    @SerialName("quota")
    var quota: Quota
)
