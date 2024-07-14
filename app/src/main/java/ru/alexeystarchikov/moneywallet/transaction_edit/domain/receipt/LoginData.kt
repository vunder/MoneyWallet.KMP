package ru.alexeystarchikov.moneywallet.transaction_edit.domain.receipt

import kotlinx.serialization.Serializable

@Serializable
class LoginData(
    val inn: String,
    val password: String,
    val client_secret: String
)
