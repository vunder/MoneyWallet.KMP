package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.UUIDSerializer
import java.util.*

@Serializable
data class HuaweiPurchaseResponse(
        @Serializable(with = UUIDSerializer::class)
        val id: UUID,
        val userId: String,
        val store: PurchaseStore
)
