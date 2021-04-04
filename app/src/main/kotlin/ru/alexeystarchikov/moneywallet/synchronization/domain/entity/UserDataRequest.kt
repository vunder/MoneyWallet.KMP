package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import java.util.*

data class UserDataRequest(
        val userId: String,
        var scopeId: UUID? = null
)
