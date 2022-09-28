package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
data class RuStorePurchaseModel(
    val purchaseId: String,
    val orderId: String,
    val isFree: Boolean
)
