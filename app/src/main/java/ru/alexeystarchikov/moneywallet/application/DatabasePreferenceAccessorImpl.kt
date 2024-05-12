package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.domain.DatabasePreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider

class DatabasePreferenceAccessorImpl(context: Context) : DatabasePreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    private val _autoBackupFlow = MutableStateFlow(0)
    private val _autoBackupPeriodFlow = MutableStateFlow(0)
    private val _autoBackupAuthProviderFlow = MutableStateFlow(0)
    private val _autoRunDatabaseCheckFlow = MutableStateFlow(0)
    private val _resetDatabaseSettingsFlow = MutableStateFlow(0)

    override var autoBackup: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.DATABASE_AUTO_BACKUP, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.DATABASE_AUTO_BACKUP, value)
            }
        }
    override val autoBackupFlow: Flow<Boolean>
        get() = _autoBackupFlow.map { autoBackup }

    override var autoBackupPeriod: String
        get() = _preferences.getString(PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD, "3days")
            ?: "3days"
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD, value)
            }
        }
    override val autoBackupPeriodFlow: Flow<String>
        get() = _autoBackupPeriodFlow.map { autoBackupPeriod }

    override var autoBackupAuthProvider: AuthProvider
        get() = AuthProvider.valueOf(
            _preferences.getString(PreferencesHelper.DATABASE_AUTO_BACKUP_AUTH_PROVIDER, null)
                ?: AuthProvider.Microsoft.name
        )
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.DATABASE_AUTO_BACKUP_AUTH_PROVIDER, value.name)
            }
        }

    override val autoBackupAuthProviderFlow: Flow<AuthProvider>
        get() = _autoBackupAuthProviderFlow.map { autoBackupAuthProvider }

    override var autoRunDatabaseCheck: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.AUTORUN_DATABASE_CHECK, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.AUTORUN_DATABASE_CHECK, value)
            }
        }
    override val autoRunDatabaseCheckFlow: Flow<Boolean>
        get() = _autoRunDatabaseCheckFlow.map { autoRunDatabaseCheck }

    override var resetDatabaseSettings: String?
        get() = _preferences.getString(PreferencesHelper.RESET_DATABASE_SETTINGS, null)
        set(value) {
            _preferences.edit {
                if (value.isNullOrBlank())
                    remove(PreferencesHelper.RESET_DATABASE_SETTINGS)
                else
                    putString(PreferencesHelper.RESET_DATABASE_SETTINGS, value)
            }
        }
    override val resetDatabaseSettingsFlow: Flow<String?>
        get() = _resetDatabaseSettingsFlow.map { resetDatabaseSettings }

    init {
        _preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == null || key == null)
            return

        when (key) {
            PreferencesHelper.DATABASE_AUTO_BACKUP -> _autoBackupFlow.update { it + 1 }
            PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD -> _autoBackupPeriodFlow.update { it + 1 }
            PreferencesHelper.DATABASE_AUTO_BACKUP_AUTH_PROVIDER -> _autoBackupAuthProviderFlow.update { it + 1 }
            PreferencesHelper.AUTORUN_DATABASE_CHECK -> _autoRunDatabaseCheckFlow.update { it + 1 }
            PreferencesHelper.RESET_DATABASE_SETTINGS -> _resetDatabaseSettingsFlow.update { it + 1 }
        }
    }
}
