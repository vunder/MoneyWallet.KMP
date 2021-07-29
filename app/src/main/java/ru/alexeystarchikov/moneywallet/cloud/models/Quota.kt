package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName

class Quota(
    @SerialName("deleted")
    var deleted: Long? = null,

    /**
     * The Remaining.
     */
    @SerialName("remaining")
    var remaining: Long? = null,

    /**
     * The State.
     */
    @SerialName("state")
    var state: String? = null,

    /**
     * The Total.
     */
    @SerialName("total")
    var total: Long? = null,

    /**
     * The Used.
     */
    @SerialName("used")
    var used: Long? = null
)
