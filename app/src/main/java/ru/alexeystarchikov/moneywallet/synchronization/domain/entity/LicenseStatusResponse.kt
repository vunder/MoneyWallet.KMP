package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import androidx.compose.runtime.Immutable
import com.mimetis.dotmim.sync.DateSerializer
import com.mimetis.dotmim.sync.UUIDSerializer
import kotlinx.serialization.Serializable
import java.util.Date
import java.util.UUID

@Serializable
@Immutable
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
