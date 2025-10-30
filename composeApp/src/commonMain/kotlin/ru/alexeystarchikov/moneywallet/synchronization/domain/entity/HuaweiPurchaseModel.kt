package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
data class HuaweiPurchaseModel(
    val purchaseData: String,
    val dataSignature: String,
    val isFree: Boolean = false
) : Subscription {
    @Transient
    override val store: PurchaseStore = PurchaseStore.Google
}
