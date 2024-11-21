package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider

interface SynchronizationPreferenceAccessor {
    var authProvider: AuthProvider
    val authProviderFlow: Flow<AuthProvider>
    suspend fun setSyncEnabled(value: Boolean)
    val syncEnabledFlow: Flow<Boolean>
    var autoSyncEnabled: Boolean
    val autoSyncEnabledFlow: Flow<Boolean>
    var autoSyncPeriod: SyncPeriod
    val autoSyncPeriodFlow: Flow<SyncPeriod>
    var autoSyncWifiOnly: Boolean
    val autoSyncWifiOnlyFlow: Flow<Boolean>
    var syncShowResults: Boolean
    val syncShowResultsFlow: Flow<Boolean>
    var showSyncNotificationsWithResultsOnly: Boolean
    val showSyncNotificationsWithResultsOnlyFlow: Flow<Boolean>
}