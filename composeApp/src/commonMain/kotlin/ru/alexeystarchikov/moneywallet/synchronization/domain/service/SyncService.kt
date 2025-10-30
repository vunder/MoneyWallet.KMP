package ru.alexeystarchikov.moneywallet.synchronization.domain.service

import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.SyncAuthToken
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.SyncNotification
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.UserDataInformation
import kotlin.uuid.Uuid

/**
 * Synchronization data information service
 */
interface SyncService {
    /**
     * Gets information what data user has
     */
    suspend fun getUserData(authHeader: String, scopeId: Uuid?): UserDataInformation

    /**
     * Authenticates session
     */
    suspend fun authenticate(
        inputData: Map<String, String>,
        authWrapper: AuthLayerWrapper,
        notifyCallback: (SyncNotification) -> Unit,
        finishWithError: (source: String, explanation: String) -> Unit,
        finishWithException: (source: String, exception: Throwable) -> Unit,
    ): SyncAuthToken

    /**
     * Check current license status
     */
    suspend fun checkLicense(
        token: SyncAuthToken,
        purchaseService: ServerLicenseService,
        notifyCallback: (SyncNotification) -> Unit,
        finishWithError: (source: String, explanation: String) -> Unit,
        finishWithException: (source: String, exception: Throwable) -> Unit,
    ): Boolean
}
