package ru.alexeystarchikov.moneywallet.cloud.models

import kotlinx.serialization.SerialName

class Owner {
    @SerialName("application")
    var application: Identity? = null

    /**
     * The Device.
     */
    @SerialName("device")
    var device: Identity? = null

    /**
     * The User.
     */
    @SerialName("user")
    var user: Identity? = null
}
