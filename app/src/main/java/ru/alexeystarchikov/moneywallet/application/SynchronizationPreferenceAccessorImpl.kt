package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider

class SynchronizationPreferenceAccessorImpl(
    context: Context
) : SynchronizationPreferenceAccessor {
    private val preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(context) },
                keysToMigrate = setOf(
                    SYNC_ENABLED.name,
//                        AUTH_PROVIDER.name,
                    AUTO_SYNC.name,
                    AUTO_SYNC_PERIOD.name,
                    AUTO_SYNC_WIFI_ONLY.name,
                    SYNC_SHOW_RESULTS.name,
                    SYNC_SHOW_WITH_RESULTS_ONLY.name
                )
            )
        ),
        produceFile = { context.preferencesDataStoreFile(SYNC_PREFS_NAME) }
    )

    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    override var authProvider: AuthProvider
        get() = AuthProvider.valueOf(
            _preferences.getString(AUTH_PROVIDER.name, null)
                ?: AuthProvider.Microsoft.name
        )
        set(value) {
            _preferences.edit {
                putString(AUTH_PROVIDER.name, value.name)
            }
        }

    override val authProviderFlow: Flow<AuthProvider> = preferences.data
        .map {
            AuthProvider.valueOf(it[AUTH_PROVIDER] ?: AuthProvider.Microsoft.name)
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
        .map { data -> SyncPeriod.entries.first { x -> x.value == (data[AUTO_SYNC_PERIOD] ?: 0) } }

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
        val AUTH_PROVIDER = stringPreferencesKey("auth_provider")
        val SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync")
        val AUTO_SYNC_PERIOD = intPreferencesKey("auto_sync_period")
        val AUTO_SYNC_WIFI_ONLY = booleanPreferencesKey("auto_sync_wifi_only")
        val SYNC_SHOW_RESULTS = booleanPreferencesKey("sync_show_results")
        val SYNC_SHOW_WITH_RESULTS_ONLY =
            booleanPreferencesKey("sync_show_notifications_with_results_only")

        const val SYNC_PREFS_NAME = "SynchronizationPreferences.preferences_pb"
    }
}