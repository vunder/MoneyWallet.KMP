package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

data class Subscription(
    val store: PurchaseStore,
    val id: String,
    val isAutoRenewing: Boolean,
    val token: String,
    val signature: String,
    val sku: String,
    val purchaseTime: Long,
    val originalJson: String,
    val payload: String
)
