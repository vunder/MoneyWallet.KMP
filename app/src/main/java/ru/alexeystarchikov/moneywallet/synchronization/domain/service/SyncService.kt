package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataInformation
import java.util.*

/**
 * Synchronization data information service
 */
interface SyncService {
    /**
     * Gets information what data user has
     */
    suspend fun getUserData(authHeader: String, scopeId: UUID?): UserDataInformation
}
