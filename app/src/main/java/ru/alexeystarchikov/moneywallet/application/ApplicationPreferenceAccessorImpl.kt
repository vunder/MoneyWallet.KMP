package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.preference.PreferenceManager
import com.benasher44.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.models.Theme
import java.util.Locale

class ApplicationPreferenceAccessorImpl(context: Context) : ApplicationPreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val preferences = PreferenceDataStoreFactory.create(
        migrations = listOf(
            SharedPreferencesMigration(
                produceSharedPreferences = { PreferenceManager.getDefaultSharedPreferences(context) },
                keysToMigrate = setOf(
                    APP_THEME.name,
                    USE_DYNAMIC_COLOR.name,
                    APP_LANGUAGE.name,
                    SHOW_YEARLY_VALUES_ON_DASHBOARD.name,
                    YEARLY_VALUES_ON_DASHBOARD_MONTH.name,
                    APP_EXTENDED_PREFERENCES.name,
                    TRANSACTION_OPERATIONS.name
                )
            )
        ),
        produceFile = { context.preferencesDataStoreFile(APP_PREFS_NAME) }
    )
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    private val _themeFlow = MutableStateFlow(0)
    private val _useDynamicColorFlow = MutableStateFlow(0)
    private val _languageFlow = MutableStateFlow(0)
    private val _yearlyDashboardValuesFlow = MutableStateFlow(0)
    private val _yearlyDashboardValuesMonthFlow = MutableStateFlow(0)
    private val _extendedPreferencesFlow = MutableStateFlow(0)
    private val _transactionOperationsFlow = MutableStateFlow(0)

    // Runtime
    private val _accountsOrderFlow = MutableStateFlow(0)
    private val _budgetsOrderFlow = MutableStateFlow(0)
    private val _showClosedAccountsFlow = MutableStateFlow(0)
    private val _showAccountGroupsFlow = MutableStateFlow(0)

    // Runtime - Transactions
    private val _preserveDecimalsFlow = MutableStateFlow(0)
    private val _showQrScanIconFlow = MutableStateFlow(0)

    override suspend fun backup(): List<Option> {
        val data = preferences.data.first()
        return listOfNotNull(
            data[APP_THEME]?.let {
                Option("application.theme", it)
            },
            data[USE_DYNAMIC_COLOR]?.let {
                Option("application.usedynamiccolor", java.lang.Boolean.toString(it))
            },
            data[APP_LANGUAGE]?.let {
                if (it != "System")
                    Option("application.currentlanguage", it)
                else
                    null
            },
            data[SHOW_YEARLY_VALUES_ON_DASHBOARD]?.let {
                Option("application.yearlyvaluesondashboard", java.lang.Boolean.toString(it))
            },
            data[YEARLY_VALUES_ON_DASHBOARD_MONTH]?.let {
                Option("application.yearlyvaluesondashboardmonth", it.toString())
            },
            data[TRANSACTION_OPERATIONS]?.let {
                Option("application.transactionoperations", it.toString())
            },
        )
    }

    override suspend fun restore(options: List<Option>) {
        preferences.edit { data ->
            options.firstOrNull { it.name == "application.theme" && !it.value.isNullOrBlank() }
                ?.let { data[APP_THEME] = it.value!! }
            options.firstOrNull { it.name == "application.usedynamiccolor" && !it.value.isNullOrBlank() }
                ?.let { data[USE_DYNAMIC_COLOR] = java.lang.Boolean.parseBoolean(it.value) }
            options.firstOrNull { it.name == "application.currentlanguage" && !it.value.isNullOrBlank() && it.value != "System" }
                ?.let { data[APP_LANGUAGE] = it.value!! }
            options.firstOrNull { it.name == "application.yearlyvaluesondashboard" && !it.value.isNullOrBlank() }
                ?.let {
                    data[SHOW_YEARLY_VALUES_ON_DASHBOARD] = java.lang.Boolean.parseBoolean(it.value)
                }
            options.firstOrNull { it.name == "application.yearlyvaluesondashboardmonth" && !it.value.isNullOrBlank() }
                ?.let { data[YEARLY_VALUES_ON_DASHBOARD_MONTH] = it.value!!.toInt() }
            options.firstOrNull { it.name == "application.transactionoperations" && !it.value.isNullOrBlank() }
                ?.let { data[TRANSACTION_OPERATIONS] = it.value!!.toInt() }
        }
    }

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

    override suspend fun setTheme(value: Theme) {
        preferences.edit { it[APP_THEME] = value.name }
    }

    override val themeFlow: Flow<Theme> = preferences.data
        .map { it[APP_THEME] ?: "System" }
        .map { Theme.fromString(it) }

    override suspend fun setUseDynamicColor(value: Boolean) {
        preferences.edit { it[USE_DYNAMIC_COLOR] = value }
    }

    override val useDynamicColorFlow: Flow<Boolean> = preferences.data
        .map { it[USE_DYNAMIC_COLOR] ?: true }

    override suspend fun setLanguage(value: String) {
        preferences.edit { it[APP_LANGUAGE] = value }
    }

    override val languageFlow: Flow<String> = preferences.data
        .map { it[APP_LANGUAGE] ?: "System" }

    override suspend fun setYearlyDashboardValues(value: Boolean) {
        preferences.edit { it[SHOW_YEARLY_VALUES_ON_DASHBOARD] = value }
    }

    override val yearlyDashboardValuesFlow: Flow<Boolean> = preferences.data
        .map { it[SHOW_YEARLY_VALUES_ON_DASHBOARD] ?: false }

    override suspend fun setYearlyDashboardValuesMonth(value: Int) {
        preferences.edit { it[YEARLY_VALUES_ON_DASHBOARD_MONTH] = value }
    }

    override val yearlyDashboardValuesMonthFlow: Flow<Int> = preferences.data
        .map { it[YEARLY_VALUES_ON_DASHBOARD_MONTH] ?: 0 }

    override suspend fun setExtendedPreferences(value: Boolean) {
        preferences.edit { it[APP_EXTENDED_PREFERENCES] = value }
    }

    override val extendedPreferencesFlow: Flow<Boolean> = preferences.data
        .map { it[APP_EXTENDED_PREFERENCES] ?: false }

    override suspend fun setTransactionOperations(value: TransactionOperations) {
        preferences.edit { it[TRANSACTION_OPERATIONS] = value.value }
    }

    override val transactionOperationsFlow: Flow<TransactionOperations> = preferences.data
        .map { it[TRANSACTION_OPERATIONS] ?: TransactionOperations.DefaultSet.value }
        .map { TransactionOperations(it) }

    override var lastUsedCategoryId: Uuid
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_CATEGORY_ID)
        set(value) {
            _preferences.edit {
                putUUID(PreferencesHelper.LAST_USED_CATEGORY_ID, value)
            }
        }

    override fun resetLastUsedCategory() =
        _preferences.edit { remove(PreferencesHelper.LAST_USED_CATEGORY_ID) }

    override var lastUsedTransferAccountId: Uuid
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_TRANSFER_ACCOUNT_ID)
        set(value) {
            _preferences.edit {
                putUUID(PreferencesHelper.LAST_USED_TRANSFER_ACCOUNT_ID, value)
            }
        }

    override fun resetLastUsedTransferAccount() =
        _preferences.edit { remove(PreferencesHelper.LAST_USED_TRANSFER_ACCOUNT_ID) }

    override var lastUsedAccountId: Uuid
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_ACCOUNT_ID)
        set(value) {
            _preferences.edit {
                putUUID(PreferencesHelper.LAST_USED_ACCOUNT_ID, value)
            }
        }

    override fun resetLastUsedAccount() =
        _preferences.edit { remove(PreferencesHelper.LAST_USED_ACCOUNT_ID) }

    override var lastUsedProjectId: Uuid
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_PROJECT_ID)
        set(value) = _preferences.edit { putUUID(PreferencesHelper.LAST_USED_PROJECT_ID, value) }

    override var accountsOrder: List<Uuid>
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
    override val accountsOrderFlow: Flow<List<Uuid>>
        get() = _accountsOrderFlow.map { accountsOrder }

    override var budgetsOrder: List<Uuid>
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
    override val budgetsOrderFlow: Flow<List<Uuid>>
        get() = _budgetsOrderFlow.map { budgetsOrder }

    override var showClosedAccounts: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, value)
            }
        }
    override val showClosedAccountsFlow: Flow<Boolean>
        get() = _showClosedAccountsFlow.map { showClosedAccounts }

    override var showAccountGroups: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS, value)
            }
        }
    override val showAccountGroupsFlow: Flow<Boolean>
        get() = _showAccountGroupsFlow.map { showAccountGroups }

    override var preserveDecimals: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.PRESERVE_DECIMALS, value)
            }
        }
    override val preserveDecimalsFlow: Flow<Boolean>
        get() = _preserveDecimalsFlow.map { preserveDecimals }

    override var showQrScanIcon: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.QRCODE_SCAN_ICON_VISIBLE, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.QRCODE_SCAN_ICON_VISIBLE, value)
            }
        }
    override val showQrScanIconFlow: Flow<Boolean>
        get() = _showQrScanIconFlow.map { showQrScanIcon }

    init {
        _preferences.registerOnSharedPreferenceChangeListener(this)
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (sharedPreferences == null || key == null)
            return

        when (key) {
            PreferencesHelper.APP_THEME -> _themeFlow.update { it + 1 }
            PreferencesHelper.USE_DYNAMIC_COLOR -> _useDynamicColorFlow.update { it + 1 }
            PreferencesHelper.APP_LANGUAGE -> _languageFlow.update { it + 1 }
            PreferencesHelper.APP_EXTENDED_PREFERENCES -> _extendedPreferencesFlow.update { it + 1 }
            PreferencesHelper.SHOW_YEARLY_VALUES_ON_DASHBOARD -> _yearlyDashboardValuesFlow.update { it + 1 }
            PreferencesHelper.YEARLY_VALUES_ON_DASHBOARD_MONTH -> _yearlyDashboardValuesMonthFlow.update { it + 1 }
            PreferencesHelper.TRANSACTION_OPERATIONS -> _transactionOperationsFlow.update { it + 1 }
            PreferencesHelper.SHOW_CLOSED_ACCOUNTS -> _showClosedAccountsFlow.update { it + 1 }
            PreferencesHelper.ACCOUNTS_ORDER -> _accountsOrderFlow.update { it + 1 }
            PreferencesHelper.BUDGETS_ORDER -> _budgetsOrderFlow.update { it + 1 }
            PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS -> _showAccountGroupsFlow.update { it + 1 }
            PreferencesHelper.PRESERVE_DECIMALS -> _preserveDecimalsFlow.update { it + 1 }
            PreferencesHelper.QRCODE_SCAN_ICON_VISIBLE -> _showQrScanIconFlow.update { it + 1 }
        }
    }

    private companion object {
        val APP_THEME = stringPreferencesKey("app_theme")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SHOW_YEARLY_VALUES_ON_DASHBOARD = booleanPreferencesKey("yearly_values_on_dashboard")
        val YEARLY_VALUES_ON_DASHBOARD_MONTH = intPreferencesKey("yearly_values_on_dashboard_month")
        val APP_EXTENDED_PREFERENCES = booleanPreferencesKey("application_extended_preferences")
        val TRANSACTION_OPERATIONS = intPreferencesKey("transaction_operations")

        const val APP_PREFS_NAME = "ApplicationPreferences"
    }
}
