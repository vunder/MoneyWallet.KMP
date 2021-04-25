package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
data class HuaweiPurchaseModel(
        val purchaseData: String,
        val dataSignature: String,
        val isFree: Boolean
)
