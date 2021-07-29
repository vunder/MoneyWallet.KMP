package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName

class Identity {
    @SerialName("displayName")
    var displayName: String? = null

    /**
     * The Id.
     */
    @SerialName("id")
    var id: String? = null
}
