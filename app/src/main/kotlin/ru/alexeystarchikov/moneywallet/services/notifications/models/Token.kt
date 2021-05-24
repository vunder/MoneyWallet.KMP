package ru.alexeystarchikov.moneywallet.services.notifications.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class Token {
    @SerialName("token_type")
    var tokenType: String = ""

    @SerialName("expires_in")
    var expiresIn: Int = 0

    @SerialName("scope")
    var scope: String = ""

    @SerialName("access_token")
    var accessToken: String = ""

    @SerialName("refresh_token")
    var refreshToken: String = ""

    @SerialName("authentication_token")
    var authenticationToken: String = ""

    @SerialName("user_id")
    var userId: String = ""
}
