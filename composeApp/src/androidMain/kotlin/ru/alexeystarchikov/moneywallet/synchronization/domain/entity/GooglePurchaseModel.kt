package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
data class GooglePurchaseModel(
        val orderId: String,
        val isAutoRenewal: Boolean,
        val purchaseToken: String,
        val signature: String,
        val sku: String,
        val purchaseTime: Long,
        val originJson: String,
        val purchaseState: Int,
        val developerPayload: String,
        val isFree: Boolean
)
