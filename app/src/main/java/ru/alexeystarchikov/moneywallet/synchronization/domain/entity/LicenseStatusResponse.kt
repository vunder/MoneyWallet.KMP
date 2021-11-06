package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import kotlinx.serialization.Serializable
import com.mimetis.dotmim.sync.DateSerializer
import com.mimetis.dotmim.sync.UUIDSerializer
import java.util.*

@Serializable
class LicenseStatusResponse(
        @Serializable(with = UUIDSerializer::class)
        val id: UUID,
        val userId: String,
        @Serializable(with = DateSerializer::class)
        val expiresOn: Date,
        val isActive: Boolean,
        val purchaseStore: PurchaseStore,
        val isValid: Boolean,
        val isFree: Boolean,
        /// Has already used free sync month
        val hadFree: Boolean,
        val validity: Validity
)
