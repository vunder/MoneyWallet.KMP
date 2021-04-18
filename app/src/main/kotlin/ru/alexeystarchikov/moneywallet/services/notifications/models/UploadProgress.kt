package ru.alexeystarchikov.moneywallet.services.notifications.models

import kotlinx.serialization.Serializable

@Serializable
class UploadProgress {
    var expirationDateTime: String = ""
    var nextExpectedRanges: Array<String> = emptyArray()
}
