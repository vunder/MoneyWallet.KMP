package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider

class SynchronizationPreferenceAccessorImpl(context: Context) : SynchronizationPreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    private val _authProviderFlow = MutableStateFlow(0)
    private val _syncEnabledFlow = MutableStateFlow(0)
    private val _autoSyncEnabledFlow = MutableStateFlow(0)
    private val _autoSyncPeriodFlow = MutableStateFlow(0)
    private val _autoSyncWifiOnlyFlow = MutableStateFlow(0)
    private val _syncShowResultsFlow = MutableStateFlow(0)
    private val _showSyncNotificationsWithResultsOnlyFlow = MutableStateFlow(0)

    override var authProvider: AuthProvider
        get() = AuthProvider.valueOf(
            _preferences.getString(PreferencesHelper.AUTH_PROVIDER, null)
                ?: AuthProvider.Microsoft.name
        )
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.AUTH_PROVIDER, value.name)
            }
        }

    override val authProviderFlow: Flow<AuthProvider>
        get() = _authProviderFlow.map { authProvider }

    override var syncEnabled: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SYNC_ENABLED, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SYNC_ENABLED, value)
            }
        }
    override val syncEnabledFlow: Flow<Boolean>
        get() = _syncEnabledFlow.map { syncEnabled }

    override var autoSyncEnabled: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.AUTO_SYNC, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.AUTO_SYNC, value)
            }
        }
    override val autoSyncEnabledFlow: Flow<Boolean>
        get() = _autoSyncEnabledFlow.map { autoSyncEnabled }

    override var autoSyncPeriod: SyncPeriod
        get() = SyncPeriod.entries.first {
            it.value == _preferences.getInt(
                PreferencesHelper.AUTO_SYNC_PERIOD,
                0
            )
        }
        set(value) {
            _preferences.edit {
                putInt(PreferencesHelper.AUTO_SYNC_PERIOD, value.value)
            }
        }
    override val autoSyncPeriodFlow: Flow<SyncPeriod>
        get() = _autoSyncPeriodFlow.map { autoSyncPeriod }

    override var autoSyncWifiOnly: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.AUTO_SYNC_WIFI_ONLY, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.AUTO_SYNC_WIFI_ONLY, value)
            }
        }
    override val autoSyncWifiOnlyFlow: Flow<Boolean>
        get() = _autoSyncWifiOnlyFlow.map { autoSyncWifiOnly }

    override var syncShowResults: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SYNC_SHOW_RESULTS, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SYNC_SHOW_RESULTS, value)
            }
        }
    override val syncShowResultsFlow: Flow<Boolean>
        get() = _syncShowResultsFlow.map { syncShowResults }

    override var showSyncNotificationsWithResultsOnly: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SYNC_SHOW_WITH_RESULTS_ONLY, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SYNC_SHOW_WITH_RESULTS_ONLY, value)
            }
        }
    override val showSyncNotificationsWithResultsOnlyFlow: Flow<Boolean>
        get() = _showSyncNotificationsWithResultsOnlyFlow.map { showSyncNotificationsWithResultsOnly }

    init {
        _preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == null || key == null)
            return

        when (key) {
            PreferencesHelper.AUTH_PROVIDER -> _authProviderFlow.update { it + 1 }
            PreferencesHelper.SYNC_ENABLED -> _syncEnabledFlow.update { it + 1 }
            PreferencesHelper.AUTO_SYNC -> _autoSyncEnabledFlow.update { it + 1 }
            PreferencesHelper.AUTO_SYNC_PERIOD -> _autoSyncPeriodFlow.update { it + 1 }
            PreferencesHelper.AUTO_SYNC_WIFI_ONLY -> _autoSyncWifiOnlyFlow.update { it + 1 }
            PreferencesHelper.SYNC_SHOW_RESULTS -> _syncShowResultsFlow.update { it + 1 }
            PreferencesHelper.SYNC_SHOW_WITH_RESULTS_ONLY -> _showSyncNotificationsWithResultsOnlyFlow.update { it + 1 }
        }
    }
}