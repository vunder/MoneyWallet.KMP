package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import java.util.*

data class GooglePurchaseResponse(
        val id: UUID,
        val userId: String,
        val store: PurchaseStore
)
