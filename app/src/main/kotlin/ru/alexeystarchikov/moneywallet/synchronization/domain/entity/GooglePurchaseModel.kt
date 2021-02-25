package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

data class GooglePurchaseModel(
        val purchaseToken: String,
        val subscriptionId: String,
        val isFree: Boolean
)
