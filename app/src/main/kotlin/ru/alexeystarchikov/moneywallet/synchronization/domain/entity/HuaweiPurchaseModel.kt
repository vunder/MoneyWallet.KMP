package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

data class HuaweiPurchaseModel(
        val purchaseData: String,
        val dataSignature: String,
        val isFree: Boolean
)
