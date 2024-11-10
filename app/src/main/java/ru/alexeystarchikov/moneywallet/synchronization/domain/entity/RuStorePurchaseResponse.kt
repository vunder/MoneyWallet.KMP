package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import com.benasher44.uuid.Uuid
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer

@Serializable
class RuStorePurchaseResponse(
    @Serializable(with = UuidSerializer::class)
    val id: Uuid,
    val userId: String,
    val store: PurchaseStore
)
