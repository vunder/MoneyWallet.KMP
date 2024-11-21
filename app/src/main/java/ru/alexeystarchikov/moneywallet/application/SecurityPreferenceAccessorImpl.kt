package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.decrypt
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import ru.alexeystarchikov.moneywallet.encrypt

class SecurityPreferenceAccessorImpl(
    context: Context
) : SecurityPreferenceAccessor {
    private val preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(context) },
                keysToMigrate = setOf(
                    PASSWORD_PIN_VALUE.name,
                    PASSWORD_PROTECTION.name,
                    BIOMETRICS_PROTECTION.name,
                    PROTECT_QUICK_INPUT.name,
                    LOCK_IN_BACKGROUND.name
                )
            )
        ),
        produceFile = { context.preferencesDataStoreFile(SECURITY_PREFS_NAME) }
    )

    override suspend fun setPasswordProtection(value: Boolean) {
        preferences.edit {
            it[PASSWORD_PROTECTION] = value
            if (!value)
                it.remove(PASSWORD_PIN_VALUE)
        }
    }

    override val passwordProtectionFlow: Flow<Boolean> =
        preferences.data
            .map { it[PASSWORD_PROTECTION] ?: false }

    override suspend fun setPasswordPin(value: String) {
        preferences.edit {
            if (value.isBlank()) {
                it.remove(PASSWORD_PIN_VALUE)
                it[PASSWORD_PROTECTION] = false
            } else {
                it[PASSWORD_PIN_VALUE] = value.encrypt()
            }
        }
    }

    override val passwordPinFlow: Flow<String> =
        preferences.data
            .map { it[PASSWORD_PIN_VALUE]?.decrypt() ?: "" }

    override suspend fun setUseBiometric(value: Boolean) {
        preferences.edit {
            it[BIOMETRICS_PROTECTION] = value
        }
    }

    override val useBiometricFlow: Flow<Boolean> =
        preferences.data
            .map { it[BIOMETRICS_PROTECTION] ?: false }

    override suspend fun setProtectQuickInput(value: Boolean) {
        preferences.edit {
            it[PROTECT_QUICK_INPUT] = value
        }
    }

    override val protectQuickInputFlow: Flow<Boolean> =
        preferences.data
            .map { it[PROTECT_QUICK_INPUT] ?: true }

    override suspend fun setLockInBackground(value: Boolean) {
        preferences.edit {
            it[LOCK_IN_BACKGROUND] = value
        }
    }

    override val lockInBackgroundFlow: Flow<Boolean> =
        preferences.data
            .map { it[LOCK_IN_BACKGROUND] ?: true }

    private companion object {
        private val PASSWORD_PIN_VALUE = stringPreferencesKey("password_pin_value")
        private val PASSWORD_PROTECTION = booleanPreferencesKey("password_protection")
        private val BIOMETRICS_PROTECTION = booleanPreferencesKey("security_biometrics")
        private val PROTECT_QUICK_INPUT = booleanPreferencesKey("protect_quick_input")
        private val LOCK_IN_BACKGROUND = booleanPreferencesKey("lock_in_background")

        private const val SECURITY_PREFS_NAME = "SecurityPreferences"
    }
}
