package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.decrypt
import ru.alexeystarchikov.moneywallet.domain.SecurityPreferenceAccessor
import ru.alexeystarchikov.moneywallet.encrypt

class SecurityPreferenceAccessorImpl(
    private val context: Context
) : SecurityPreferenceAccessor {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
        name = SECURITY_PREFS_NAME,
        produceMigrations = { ctx ->
            listOf(
                SharedPreferencesMigration(
                    produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(ctx) },
                    keysToMigrate = setOf(
                        PASSWORD_PIN_VALUE.name,
                        PASSWORD_PROTECTION.name,
                        BIOMETRICS_PROTECTION.name,
                        PROTECT_QUICK_INPUT.name,
                        LOCK_IN_BACKGROUND.name
                    )
                )
            )
        }
    )

    override suspend fun setPasswordProtection(value: Boolean) {
        context.dataStore.edit {
            it[PASSWORD_PROTECTION] = value
            if (!value)
                it.remove(PASSWORD_PIN_VALUE)
        }
    }

    override val passwordProtectionFlow: Flow<Boolean> =
        context.dataStore.data
            .map { it[PASSWORD_PROTECTION] ?: false }

    override suspend fun setPasswordPin(value: String) {
        context.dataStore.edit {
            if (value.isBlank()) {
                it.remove(PASSWORD_PIN_VALUE)
                it[PASSWORD_PROTECTION] = false
            } else {
                it[PASSWORD_PIN_VALUE] = value.encrypt()
            }
        }
    }

    override val passwordPinFlow: Flow<String> =
        context.dataStore.data
            .map { it[PASSWORD_PIN_VALUE]?.decrypt() ?: "" }

    override suspend fun setUseBiometric(value: Boolean) {
        context.dataStore.edit {
            it[BIOMETRICS_PROTECTION] = value
        }
    }

    override val useBiometricFlow: Flow<Boolean> =
        context.dataStore.data
            .map { it[BIOMETRICS_PROTECTION] ?: false }

    override suspend fun setProtectQuickInput(value: Boolean) {
        context.dataStore.edit {
            it[PROTECT_QUICK_INPUT] = value
        }
    }

    override val protectQuickInputFlow: Flow<Boolean> =
        context.dataStore.data
            .map { it[PROTECT_QUICK_INPUT] ?: true }

    override suspend fun setLockInBackground(value: Boolean) {
        context.dataStore.edit {
            it[LOCK_IN_BACKGROUND] = value
        }
    }

    override val lockInBackgroundFlow: Flow<Boolean> =
        context.dataStore.data
            .map { it[LOCK_IN_BACKGROUND] ?: true }

    private companion object {
        private val PASSWORD_PIN_VALUE = stringPreferencesKey("password_pin_value")
        private val PASSWORD_PROTECTION = booleanPreferencesKey("password_protection")
        private val BIOMETRICS_PROTECTION = booleanPreferencesKey("security_biometrics")
        private val PROTECT_QUICK_INPUT = booleanPreferencesKey("protect_quick_input")
        private val LOCK_IN_BACKGROUND = booleanPreferencesKey("lock_in_background")

        private const val SECURITY_PREFS_NAME = "SecurityPreferences.preferences_pb"
    }
}
