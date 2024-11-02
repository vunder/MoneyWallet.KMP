package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.decrypt
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import ru.alexeystarchikov.moneywallet.encrypt
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper

class SecurityPreferenceAccessorImpl(
    context: Context
) : SecurityPreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    private val _passwordProtectionFlow = MutableStateFlow(0)
    private val _passwordPinFlow = MutableStateFlow(0)
    private val _useBiometricFlow = MutableStateFlow(0)
    private val _protectQuickInputFlow = MutableStateFlow(0)
    private val _lockInBackgroundFlow = MutableStateFlow(0)

    override var passwordProtection: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.PASSWORD_PROTECTION, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.PASSWORD_PROTECTION, value)
                if (!value)
                    remove(PreferencesHelper.PASSWORD_PIN_VALUE)
            }
        }
    override val passwordProtectionFlow: Flow<Boolean>
        get() = _passwordProtectionFlow.map { passwordProtection }

    override var passwordPin: String
        get() = _preferences.getString(PreferencesHelper.PASSWORD_PIN_VALUE, "")?.decrypt() ?: ""
        set(value) {
            _preferences.edit {
                if (value.isBlank())
                    remove(PreferencesHelper.PASSWORD_PIN_VALUE)
                else
                    putString(PreferencesHelper.PASSWORD_PIN_VALUE, value.encrypt())
            }
        }
    override val passwordPinFlow: Flow<String>
        get() = _passwordPinFlow.map { passwordPin }

    override var useBiometric: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, value)
            }
        }
    override val useBiometricFlow: Flow<Boolean>
        get() = _useBiometricFlow.map { useBiometric }

    override var protectQuickInput: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.PROTECT_QUICK_INPUT, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.PROTECT_QUICK_INPUT, value)
            }
        }
    override val protectQuickInputFlow: Flow<Boolean>
        get() = _protectQuickInputFlow.map { protectQuickInput }

    override var lockInBackground: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.LOCK_IN_BACKGROUND, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.LOCK_IN_BACKGROUND, value)
            }
        }
    override val lockInBackgroundFlow: Flow<Boolean>
        get() = _lockInBackgroundFlow.map { lockInBackground }

    init {
        _preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == null || key == null)
            return

        when (key) {
            PreferencesHelper.PASSWORD_PROTECTION -> _passwordProtectionFlow.update { it + 1 }
            PreferencesHelper.PASSWORD_PIN_VALUE -> _passwordPinFlow.update { it + 1 }
            PreferencesHelper.BIOMETRICS_PROTECTION -> _useBiometricFlow.update { it + 1 }
            PreferencesHelper.PROTECT_QUICK_INPUT -> _protectQuickInputFlow.update { it + 1 }
            PreferencesHelper.LOCK_IN_BACKGROUND -> _lockInBackgroundFlow.update { it + 1 }
        }
    }
}
