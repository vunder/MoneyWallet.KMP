package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import com.benasher44.uuid.Uuid
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataInformation

/**
 * Synchronization data information service
 */
interface SyncService {
    /**
     * Gets information what data user has
     */
    suspend fun getUserData(authHeader: String, scopeId: Uuid?): UserDataInformation
}
