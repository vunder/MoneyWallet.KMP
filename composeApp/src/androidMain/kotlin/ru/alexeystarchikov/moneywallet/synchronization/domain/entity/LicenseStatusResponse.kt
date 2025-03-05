package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.helpers.LocalDateTimeSerializer
import ru.alexeystarchikov.moneywallet.helpers.UuidSerializer
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
@Serializable
@Immutable
class LicenseStatusResponse(
        @Serializable(with = UuidSerializer::class)
        val id: Uuid,
        val userId: String,
        @Serializable(with = LocalDateTimeSerializer::class)
        val expiresOn: LocalDateTime,
        val isActive: Boolean,
        val purchaseStore: PurchaseStore,
        val isValid: Boolean,
        val isFree: Boolean,
        /// Has already used free sync month
        val hadFree: Boolean,
        val validity: Validity
)
