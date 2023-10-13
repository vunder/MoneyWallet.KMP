package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
data class RuStorePurchaseModel(
    val purchaseId: String,
    val purchaseTime: Long,
    val orderId: String,
    val amount: Int,
    val currency: String,
    val quantity: Int,
    val developerPayload: String?,
    val isFree: Boolean,
    val invoiceToken: String?,
    val subscriptionToken: String?
)
