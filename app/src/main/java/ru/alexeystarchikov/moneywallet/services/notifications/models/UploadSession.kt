package ru.alexeystarchikov.moneywallet.services.notifications.models

import kotlinx.serialization.Serializable

@Serializable
class UploadSession {
    var uploadUrl: String = ""
    var expirationDateTime: String = ""
}
