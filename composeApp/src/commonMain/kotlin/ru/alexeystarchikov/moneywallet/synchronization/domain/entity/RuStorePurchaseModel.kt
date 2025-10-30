package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class RuStorePurchaseModel(
    val purchaseId: String,
    val purchaseTime: Long,
    val orderId: String,
    val invoiceId: String,
    val amount: Double,
    val currency: String,
    val quantity: Int,
    val developerPayload: String?,
    val subscriptionToken: String?,
    val isFree: Boolean = false
) : Subscription {
    @Transient
    override val store: PurchaseStore = PurchaseStore.Google
}
