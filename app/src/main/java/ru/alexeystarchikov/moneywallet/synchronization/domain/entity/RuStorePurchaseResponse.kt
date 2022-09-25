package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import com.mimetis.dotmim.sync.UUIDSerializer
import kotlinx.serialization.Serializable
import java.util.*

@Serializable
data class RuStorePurchaseResponse(
    @Serializable(with = UUIDSerializer::class)
    val id: UUID,
    val userId: String,
    val store: PurchaseStore
)
