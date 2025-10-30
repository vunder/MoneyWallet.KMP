package ru.alexeystarchikov.moneywallet.cloud.onedrive.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Quota(
    @SerialName("deleted")
    val deleted: Long,

    /**
     * The Remaining.
     */
    @SerialName("remaining")
    val remaining: Long,

    /**
     * The State.
     */
    @SerialName("state")
    val state: String,

    /**
     * The Total.
     */
    @SerialName("total")
    val total: Long,

    /**
     * The Used.
     */
    @SerialName("used")
    val used: Long
)
