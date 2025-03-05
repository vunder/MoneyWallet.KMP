package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataInformation
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Synchronization data information service
 */
@OptIn(ExperimentalUuidApi::class)
interface SyncService {
    /**
     * Gets information what data user has
     */
    suspend fun getUserData(authHeader: String, scopeId: Uuid?): UserDataInformation
}
