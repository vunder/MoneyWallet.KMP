package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable

@Serializable
class HuaweiPurchaseModel(
        val purchaseData: String,
        val dataSignature: String,
        val isFree: Boolean
)
