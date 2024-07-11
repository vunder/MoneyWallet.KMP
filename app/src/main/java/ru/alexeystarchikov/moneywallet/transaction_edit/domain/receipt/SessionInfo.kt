package ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt

import kotlinx.serialization.Serializable

@Serializable
class SessionInfo {
    var sessionId: String? = null
    var refresh_token: String? = null
}
