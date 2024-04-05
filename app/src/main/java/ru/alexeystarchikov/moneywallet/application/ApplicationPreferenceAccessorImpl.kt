package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.models.Theme
import java.util.Locale

class ApplicationPreferenceAccessorImpl(context: Context) : ApplicationPreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    private val _themeFlow = MutableStateFlow(0)
    private val _languageFlow = MutableStateFlow(0)
    private val _yearlyDashboardValuesFlow = MutableStateFlow(0)
    private val _yearlyDashboardValuesMonthFlow = MutableStateFlow(0)
    private val _extendedPreferencesFlow = MutableStateFlow(0)
    private val _transactionOperationsFlow = MutableStateFlow(0)

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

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
        get() = _yearlyDashboardValuesFlow.map { yearlyDashboardValues }

    override var yearlyDashboardValuesMonth: Int
        get() = _preferences.getInt(PreferencesHelper.YEARLY_VALUES_ON_DASHBOARD_MONTH, 0)
        set(value) {
            _preferences.edit {
                putInt(PreferencesHelper.YEARLY_VALUES_ON_DASHBOARD_MONTH, value)
                resetDashboard()
            }
        }

    override val yearlyDashboardValuesMonthFlow: Flow<Int>
        get() = _yearlyDashboardValuesMonthFlow.map { yearlyDashboardValuesMonth }

    override var extendedPreferences: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.APP_EXTENDED_PREFERENCES, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.APP_EXTENDED_PREFERENCES, value)
            }
        }
    override val extendedPreferencesFlow: Flow<Boolean>
        get() = _extendedPreferencesFlow.map { extendedPreferences }

    override var transactionOperations: TransactionOperations
        get() = TransactionOperations(
            _preferences.getInt(
                PreferencesHelper.TRANSACTION_OPERATIONS,
                (TransactionOperations.Confirm
                        + TransactionOperations.Delete
                        + TransactionOperations.Duplicate
                        + TransactionOperations.Schedule
                        + TransactionOperations.ChangeReceiver
                        + TransactionOperations.ChangeCategory
                        + TransactionOperations.ChangeProject
                        + TransactionOperations.ClearLocation).value
            )
        )
        set(value) {
            _preferences.edit {
                putInt(PreferencesHelper.TRANSACTION_OPERATIONS, value.value)
            }
        }

    override val transactionOperationsFlow: Flow<TransactionOperations>
        get() = _transactionOperationsFlow.map { transactionOperations }

    override fun resetDashboard() {
        _preferences.edit { resetDashboard() }
    }

    private fun SharedPreferences.Editor.resetDashboard() {
        remove("review_day_income")
        remove("review_day_expense")
        remove("review_week_income")
        remove("review_week_expense")
        remove("review_month_income")
        remove("review_month_expense")
        remove("review_year_income")
        remove("review_year_expense")
        remove("review_total_balance")
        remove("review_last_update_date")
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
            PreferencesHelper.APP_EXTENDED_PREFERENCES -> _extendedPreferencesFlow.update { it + 1 }
            PreferencesHelper.SHOW_YEARLY_VALUES_ON_DASHBOARD -> _yearlyDashboardValuesFlow.update { it + 1 }
            PreferencesHelper.YEARLY_VALUES_ON_DASHBOARD_MONTH -> _yearlyDashboardValuesMonthFlow.update { it + 1 }
            PreferencesHelper.TRANSACTION_OPERATIONS -> _transactionOperationsFlow.update { it + 1 }
        }
    }
}
