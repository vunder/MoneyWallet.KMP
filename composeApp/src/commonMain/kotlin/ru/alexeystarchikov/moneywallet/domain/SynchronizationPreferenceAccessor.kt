package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider

interface SynchronizationPreferenceAccessor {
    suspend fun setEverShowedDataProcessing(value: Boolean)
    val everShowedDataProcessing: Flow<Boolean>
    suspend fun setAuthProvider(value: SyncAuthProvider)
    val authProviderFlow: Flow<SyncAuthProvider>
    suspend fun setSyncEnabled(value: Boolean)
    val syncEnabledFlow: Flow<Boolean>
    suspend fun setAutoSyncEnabled(value: Boolean)
    val autoSyncEnabledFlow: Flow<Boolean>
    suspend fun setAutoSyncPeriod(value: SyncPeriod)
    val autoSyncPeriodFlow: Flow<SyncPeriod>
    suspend fun setAutoSyncWifiOnly(value: Boolean)
    val autoSyncWifiOnlyFlow: Flow<Boolean>
    suspend fun setSyncShowResults(value: Boolean)
    val syncShowResultsFlow: Flow<Boolean>
    suspend fun setShowSyncNotificationsWithResultsOnly(value: Boolean)
    val showSyncNotificationsWithResultsOnlyFlow: Flow<Boolean>
}
