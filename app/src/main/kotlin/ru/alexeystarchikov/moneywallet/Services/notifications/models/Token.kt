package ru.alexeystarchikov.moneywallet.Services.notifications.models

import com.google.gson.annotations.SerializedName

class Token {
    @SerializedName("token_type")
    var tokenType: String = ""

    @SerializedName("expires_in")
    var expiresIn: Int = 0

    @SerializedName("scope")
    var scope: String = ""

    @SerializedName("access_token")
    var accessToken: String = ""

    @SerializedName("refresh_token")
    var refreshToken: String = ""

    @SerializedName("user_id")
    var userId: String = ""
}
