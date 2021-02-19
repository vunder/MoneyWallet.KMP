package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import java.util.*

data class HuaweiPurchaseResponse(
        val id: UUID,
        val userId: String,
        val store: PurchaseStore
)
