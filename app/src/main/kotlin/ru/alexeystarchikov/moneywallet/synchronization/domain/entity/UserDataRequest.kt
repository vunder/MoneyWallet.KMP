package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.UUIDSerializer
import java.util.*

@Serializable
data class UserDataRequest(
//        val userId: String,
        @Serializable(with = UUIDSerializer::class)
        var scopeId: UUID? = null
)
