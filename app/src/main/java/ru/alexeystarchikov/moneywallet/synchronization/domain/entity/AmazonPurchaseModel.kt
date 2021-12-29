package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
data class AmazonPurchaseModel(
    val orderId: String,
    val isFree: Boolean
)
