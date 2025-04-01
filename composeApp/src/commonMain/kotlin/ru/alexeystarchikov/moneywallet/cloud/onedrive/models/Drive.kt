package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Drive(
    @SerialName("id")
    val id: String = "",

    /**
     * The Drive Type.
     */
    @SerialName("driveType")
    val driveType: String = "",

    /**
     * The Owner.
     */
    @SerialName("owner")
    val owner: IdentitySet? = null,

    /**
     * The Quota.
     */
    @SerialName("quota")
    val quota: Quota? = null
)
