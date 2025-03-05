package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Serializable
class RuStorePurchaseResponse(
    @Serializable(with = UuidSerializer::class)
    val id: Uuid,
    val userId: String,
    val store: PurchaseStore
)
