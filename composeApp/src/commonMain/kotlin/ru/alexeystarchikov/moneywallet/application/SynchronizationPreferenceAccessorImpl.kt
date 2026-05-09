package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.SyncAuthProvider

class SynchronizationPreferenceAccessorImpl(
    dataStoreFactory: DataStoreFactory
) : SynchronizationPreferenceAccessor {
    private val preferences = dataStoreFactory.create(SYNC_PREFS_NAME)

    override suspend fun setEverShowedDataProcessing(value: Boolean) {
        preferences.edit { it[EVER_SHOWED] = value }
    }

    override val everShowedDataProcessing: Flow<Boolean> = preferences.data
        .map { it[EVER_SHOWED] ?: false }

    override suspend fun setAuthProvider(value: SyncAuthProvider) {
        preferences.edit { it[AUTH_PROVIDER] = value.name }
    }

    override val authProviderFlow: Flow<SyncAuthProvider> = preferences.data
        .map {
            runCatching {
                SyncAuthProvider.valueOf(it[AUTH_PROVIDER] ?: SyncAuthProvider.Microsoft.name)
            }.getOrElse { SyncAuthProvider.Microsoft }
        }

    override suspend fun setSyncEnabled(value: Boolean) {
        preferences.edit {
            it[SYNC_ENABLED] = value
        }
    }

    override val syncEnabledFlow: Flow<Boolean> = preferences.data
        .map { it[SYNC_ENABLED] ?: false }

    override suspend fun setAutoSyncEnabled(value: Boolean) {
        preferences.edit {
            it[AUTO_SYNC] = value
        }
    }

    override val autoSyncEnabledFlow: Flow<Boolean> = preferences.data
        .map { it[AUTO_SYNC] ?: false }

    override suspend fun setAutoSyncPeriod(value: SyncPeriod) {
        preferences.edit {
            it[AUTO_SYNC_PERIOD] = value.value
        }
    }

    override val autoSyncPeriodFlow: Flow<SyncPeriod> = preferences.data
        .map { data ->
            val lookupValue = data[AUTO_SYNC_PERIOD] ?: 0
            SyncPeriod.entries.first { x -> x.value == lookupValue }
        }

    override suspend fun setAutoSyncWifiOnly(value: Boolean) {
        preferences.edit {
            it[AUTO_SYNC_WIFI_ONLY] = value
        }
    }

    override val autoSyncWifiOnlyFlow: Flow<Boolean> = preferences.data
        .map { it[AUTO_SYNC_WIFI_ONLY] ?: true }

    override suspend fun setSyncShowResults(value: Boolean) {
        preferences.edit {
            it[SYNC_SHOW_RESULTS] = value
        }
    }

    override val syncShowResultsFlow: Flow<Boolean> = preferences.data
        .map { it[SYNC_SHOW_RESULTS] ?: true }

    override suspend fun setShowSyncNotificationsWithResultsOnly(value: Boolean) {
        preferences.edit {
            it[SYNC_SHOW_WITH_RESULTS_ONLY] = value
        }
    }

    override val showSyncNotificationsWithResultsOnlyFlow: Flow<Boolean> = preferences.data
        .map { it[SYNC_SHOW_WITH_RESULTS_ONLY] ?: false }

    private companion object {
        val EVER_SHOWED = booleanPreferencesKey("ever_showed")
        val AUTH_PROVIDER = stringPreferencesKey("auth_provider")
        val SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val AUTO_SYNC_PERIOD = intPreferencesKey("auto_sync_period")
        val AUTO_SYNC_WIFI_ONLY = booleanPreferencesKey("auto_sync_wifi_only")
        val SYNC_SHOW_RESULTS = booleanPreferencesKey("sync_show_results")
        val SYNC_SHOW_WITH_RESULTS_ONLY =
            booleanPreferencesKey("sync_show_notifications_with_results_only")

        const val SYNC_PREFS_NAME = "SynchronizationPreferences"
    }
}
