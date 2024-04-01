package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Quota(
    @SerialName("deleted")
    var deleted: Long,

    /**
     * The Remaining.
     */
    @SerialName("remaining")
    var remaining: Long,

    /**
     * The State.
     */
    @SerialName("state")
    var state: String,

    /**
     * The Total.
     */
    @SerialName("total")
    var total: Long,

    /**
     * The Used.
     */
    @SerialName("used")
    var used: Long
)
