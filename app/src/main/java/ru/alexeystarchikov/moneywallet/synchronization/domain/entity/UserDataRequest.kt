package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable
import com.mimetis.dotmim.sync.UUIDSerializer
import java.util.*

@Serializable
class UserDataRequest(
//        val userId: String,
        @Serializable(with = UUIDSerializer::class)
        var scopeId: UUID? = null
)
