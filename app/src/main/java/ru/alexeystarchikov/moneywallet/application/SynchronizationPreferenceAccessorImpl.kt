package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider

class SynchronizationPreferenceAccessorImpl(
    context: Context
) : SynchronizationPreferenceAccessor {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
        name = SYNC_PREFS_NAME,
        produceMigrations = { ctx ->
            listOf(
                SharedPreferencesMigration(
                    produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(ctx) },
                    keysToMigrate = setOf(
                        AUTH_PROVIDER.name,
                        SYNC_ENABLED.name,
                        AUTO_SYNC.name,
                        AUTO_SYNC_PERIOD.name,
                        AUTO_SYNC_WIFI_ONLY.name,
                        SYNC_SHOW_RESULTS.name,
                        SYNC_SHOW_WITH_RESULTS_ONLY.name
                    )
                )
            )
        }
    )

    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    override suspend fun backup(): List<Option> {
        TODO("Not yet implemented")
    }

    override suspend fun restore(options: List<Option>) {
        TODO("Not yet implemented")
    }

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

    override val authProviderFlow: Flow<AuthProvider> = context.dataStore.data
        .map {
            AuthProvider.valueOf(it[AUTH_PROVIDER] ?: AuthProvider.Microsoft.name)
        }

    override var syncEnabled: Boolean
        get() = _preferences.getBoolean(SYNC_ENABLED.name, false)
        set(value) {
            _preferences.edit {
                putBoolean(SYNC_ENABLED.name, value)
            }
        }
    override val syncEnabledFlow: Flow<Boolean> = context.dataStore.data
        .map { it[SYNC_ENABLED] ?: false }

    override var autoSyncEnabled: Boolean
        get() = _preferences.getBoolean(AUTO_SYNC.name, false)
        set(value) {
            _preferences.edit {
                putBoolean(AUTO_SYNC.name, value)
            }
        }
    override val autoSyncEnabledFlow: Flow<Boolean> = context.dataStore.data
        .map { it[AUTO_SYNC] ?: false }

    override var autoSyncPeriod: SyncPeriod
        get() = SyncPeriod.entries.first {
            it.value == _preferences.getInt(
                AUTO_SYNC_PERIOD.name,
                0
            )
        }
        set(value) {
            _preferences.edit {
                putInt(AUTO_SYNC_PERIOD.name, value.value)
            }
        }
    override val autoSyncPeriodFlow: Flow<SyncPeriod> = context.dataStore.data
        .map { data -> SyncPeriod.entries.first { x -> x.value == (data[AUTO_SYNC_PERIOD] ?: 0) } }

    override var autoSyncWifiOnly: Boolean
        get() = _preferences.getBoolean(AUTO_SYNC_WIFI_ONLY.name, true)
        set(value) {
            _preferences.edit {
                putBoolean(AUTO_SYNC_WIFI_ONLY.name, value)
            }
        }
    override val autoSyncWifiOnlyFlow: Flow<Boolean> = context.dataStore.data
        .map { it[AUTO_SYNC_WIFI_ONLY] ?: true }

    override var syncShowResults: Boolean
        get() = _preferences.getBoolean(SYNC_SHOW_RESULTS.name, true)
        set(value) {
            _preferences.edit {
                putBoolean(SYNC_SHOW_RESULTS.name, value)
            }
        }
    override val syncShowResultsFlow: Flow<Boolean> = context.dataStore.data
        .map { it[SYNC_SHOW_RESULTS] ?: true }

    override var showSyncNotificationsWithResultsOnly: Boolean
        get() = _preferences.getBoolean(SYNC_SHOW_WITH_RESULTS_ONLY.name, false)
        set(value) {
            _preferences.edit {
                putBoolean(SYNC_SHOW_WITH_RESULTS_ONLY.name, value)
            }
        }
    override val showSyncNotificationsWithResultsOnlyFlow: Flow<Boolean> = context.dataStore.data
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