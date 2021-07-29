package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName

class Drive {
    @SerialName("id")
    var id: String? = null

    /**
     * The Drive Type.
     */
    @SerialName("driveType")
    var driveType: String? = null

    /**
     * The Owner.
     */
    @SerialName("owner")
    var owner: Owner? = null

    /**
     * The Quota.
     */
    @SerialName("quota")
    var quota: Quota? = null
}
