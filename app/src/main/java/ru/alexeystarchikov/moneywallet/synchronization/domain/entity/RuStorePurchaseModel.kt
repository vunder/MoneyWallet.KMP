package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
data class RuStorePurchaseModel(
    val orderId: String,
    val isFree: Boolean
)
