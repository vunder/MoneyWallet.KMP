package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import com.benasher44.uuid.Uuid
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer

@Serializable
class UserDataRequest(
//        val userId: String,
        @Serializable(with = UuidSerializer::class)
        var scopeId: Uuid? = null
)
