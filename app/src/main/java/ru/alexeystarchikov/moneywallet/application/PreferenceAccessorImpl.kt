package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Theme
import java.util.UUID

class PreferenceAccessorImpl(context: Context) : PreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)
    private val _themeFlow
        get() = MutableStateFlow(0)
    private val _languageFlow
        get() = MutableStateFlow(0)
    private val _yearlyDashboardValues
        get() = MutableStateFlow(0)
    private val _extendedPreferences
        get() = MutableStateFlow(0)

    override var theme: Theme
        get() = Theme.fromString(
            _preferences.getString(PreferencesHelper.APP_THEME, "Default") ?: "Default"
        )
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.APP_THEME, value.name)
            }
        }
    override val themeFlow: Flow<Theme>
        get() = _themeFlow.map { theme }

    override var language: String
        get() = _preferences.getString(PreferencesHelper.APP_LANGUAGE, "System") ?: "System"
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.APP_LANGUAGE, value)
            }
        }
    override val languageFlow: Flow<String>
        get() = _languageFlow.map { language }

    override var yearlyDashboardValues: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHOW_YEARLY_VALUES_ON_DASHBOARD, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SHOW_YEARLY_VALUES_ON_DASHBOARD, value)
            }
        }
    override val yearlyDashboardValuesFlow: Flow<Boolean>
        get() = _yearlyDashboardValues.map { yearlyDashboardValues }

    override var extendedPreferences: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.APP_EXTENDED_PREFERENCES, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.APP_EXTENDED_PREFERENCES, value)
            }
        }
    override val extendedPreferencesFlow: Flow<Boolean>
        get() = _extendedPreferences.map { extendedPreferences }

    override val preserveDecimals: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
    override val lastUsedAccountId: UUID
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_ACCOUNT_ID)
    override val transactionDateFormat: String
        get() = _preferences.getString(PreferencesHelper.TRANSACTION_DATE_FORMAT, "dd/MM")!!
            .replace("/", ".")
    override val showTransactionTime: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
    override val transactionTimeFormat: String
        get() = "HH:mm"
    override val autogenerateTransactionNumber: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER, false)

    override var accountsOrder: List<UUID>
        get() {
            val valueString = _preferences.getString(PreferencesHelper.ACCOUNTS_ORDER, "") ?: ""
            return valueString
                .split(",".toRegex())
                .filter { it.isNotBlank() }
                .map { it.toUUID() }
        }
        set(value) {
            _preferences.edit {
                if (value.isNotEmpty())
                    putString(
                        PreferencesHelper.ACCOUNTS_ORDER,
                        value.joinToString(",") { it.asString() })
                else
                    remove(PreferencesHelper.ACCOUNTS_ORDER)
            }
        }

    override var budgetsOrder: List<UUID>
        get() {
            val valueString = _preferences.getString(PreferencesHelper.BUDGETS_ORDER, "") ?: ""
            return valueString
                .split(",".toRegex())
                .filter { it.isNotBlank() }
                .map { it.toUUID() }
        }
        set(value) {
            _preferences.edit {
                if (value.isNotEmpty())
                    putString(
                        PreferencesHelper.BUDGETS_ORDER,
                        value.joinToString(",") { it.asString() })
                else
                    remove(PreferencesHelper.BUDGETS_ORDER)
            }
        }

    init {
        _preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == null || key == null)
            return

        when (key) {
            PreferencesHelper.APP_THEME -> _themeFlow.update { it + 1 }
            PreferencesHelper.APP_LANGUAGE -> _languageFlow.update { it + 1 }
            PreferencesHelper.APP_EXTENDED_PREFERENCES -> _extendedPreferences.update { it + 1 }
            PreferencesHelper.SHOW_YEARLY_VALUES_ON_DASHBOARD -> _yearlyDashboardValues.update { it + 1 }
        }
    }
}
