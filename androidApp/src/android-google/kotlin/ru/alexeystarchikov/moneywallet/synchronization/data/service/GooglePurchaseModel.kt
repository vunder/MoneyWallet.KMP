package ru.alexeystarchikov.moneywallet.synchronization.data.service

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.PurchaseStore
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Subscription

@Serializable
data class GooglePurchaseModel(
    val orderId: String,
    val isAutoRenewing: Boolean,
    val purchaseToken: String,
    val signature: String,
    val sku: String,
    val purchaseTime: Long,
    val originJson: String,
    val purchaseState: Int,
    val developerPayload: String,
    val isFree: Boolean = false
) : Subscription {
    @Transient
    override val store: PurchaseStore = PurchaseStore.Google
}