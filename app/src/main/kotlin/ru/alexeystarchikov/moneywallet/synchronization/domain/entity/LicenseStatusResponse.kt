package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import java.util.*

data class LicenseStatusResponse(
        val id: UUID,
        val userId: String,
        val expiresOn: Date,
        val isActive: Boolean,
        val purchaseStore: PurchaseStore,
        val isValid: Boolean,
        val isFree: Boolean,
        /// Has already used free sync month
        val hadFree: Boolean,
        val validity: Validity
)
