package ru.alexeystarchikov.moneywallet.application

import android.content.Context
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.safeDelete
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.models.Theme
import java.util.Locale

class ApplicationPreferenceAccessorImpl(context: Context) : ApplicationPreferenceAccessor {
    private val _preferences = PreferenceDataStoreFactory.create(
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
                    TRANSACTION_OPERATIONS.name,

                    LAST_USED_PROJECT_ID.name,
                    LAST_USED_CATEGORY_ID.name,
                    LAST_USED_ACCOUNT_ID.name,
                    LAST_USED_TRANSFER_ACCOUNT_ID.name,

                    ACCOUNTS_ORDER.name,
                    BUDGETS_ORDER.name,
                    SHOW_CLOSED_ACCOUNTS.name,
                    VIEW_GROUPS_OF_ACCOUNTS.name,

                    QRCODE_SCAN_ICON_VISIBLE.name
                )
            )
        ),
        produceFile = { context.preferencesDataStoreFile(APP_PREFS_NAME) }
    )

    override suspend fun backup(): List<Option> {
        val data = _preferences.data.first()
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

            data[LAST_USED_CATEGORY_ID]?.let {
                Option("application.lastusedcategoryid", it)
            },
            data[LAST_USED_PROJECT_ID]?.let {
                Option("application.lastusedprojectid", it)
            },
            data[LAST_USED_ACCOUNT_ID]?.let {
                Option("application.lastusedaccountid", it)
            },
            data[LAST_USED_TRANSFER_ACCOUNT_ID]?.let {
                Option("application.lastusedtransferaccountid", it)
            },

            data[ACCOUNTS_ORDER]?.let {
                Option("application.accountsorder", it)
            },
            data[BUDGETS_ORDER]?.let {
                Option("application.budgetsorder", it)
            },
            data[SHOW_CLOSED_ACCOUNTS]?.let {
                Option("application.viewclosedaccount", java.lang.Boolean.toString(it))
            },
            data[VIEW_GROUPS_OF_ACCOUNTS]?.let {
                Option("application.viewgroupsofaccounts", java.lang.Boolean.toString(it))
            },
            data[QRCODE_SCAN_ICON_VISIBLE]?.let {
                Option("application.qrcodescanvisible", java.lang.Boolean.toString(it))
            },
        )
    }

    override suspend fun restore(options: List<Option>) {
        _preferences.edit { data ->
            options.firstOrNull { it.name == "application.theme" && !it.value.isNullOrBlank() }
                ?.let { data[APP_THEME] = it.value!! }
                ?: run { data.safeDelete(APP_THEME) }
            options.firstOrNull { it.name == "application.usedynamiccolor" && !it.value.isNullOrBlank() }
                ?.let { data[USE_DYNAMIC_COLOR] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(USE_DYNAMIC_COLOR) }
            options.firstOrNull { it.name == "application.currentlanguage" && !it.value.isNullOrBlank() && it.value != "System" }
                ?.let { data[APP_LANGUAGE] = it.value!! }
                ?: run { data.safeDelete(APP_LANGUAGE) }
            options.firstOrNull { it.name == "application.yearlyvaluesondashboard" && !it.value.isNullOrBlank() }
                ?.let {
                    data[SHOW_YEARLY_VALUES_ON_DASHBOARD] = java.lang.Boolean.parseBoolean(it.value)
                }
                ?: run { data.safeDelete(SHOW_YEARLY_VALUES_ON_DASHBOARD) }
            options.firstOrNull { it.name == "application.yearlyvaluesondashboardmonth" && !it.value.isNullOrBlank() }
                ?.let { data[YEARLY_VALUES_ON_DASHBOARD_MONTH] = it.value!!.toInt() }
                ?: run { data.safeDelete(YEARLY_VALUES_ON_DASHBOARD_MONTH) }
            options.firstOrNull { it.name == "application.transactionoperations" && !it.value.isNullOrBlank() }
                ?.let { data[TRANSACTION_OPERATIONS] = it.value!!.toInt() }
                ?: run { data.safeDelete(TRANSACTION_OPERATIONS) }

            options.firstOrNull { it.name == "application.lastusedcategoryid" && !it.value.isNullOrBlank() }
                ?.let { data[LAST_USED_CATEGORY_ID] = it.value!! }
                ?: run { data.safeDelete(LAST_USED_CATEGORY_ID) }
            options.firstOrNull { it.name == "application.lastusedprojectid" && !it.value.isNullOrBlank() }
                ?.let { data[LAST_USED_PROJECT_ID] = it.value!! }
                ?: run { data.safeDelete(LAST_USED_PROJECT_ID) }
            options.firstOrNull { it.name == "application.lastusedaccountid" && !it.value.isNullOrBlank() }
                ?.let { data[LAST_USED_ACCOUNT_ID] = it.value!! }
                ?: run { data.safeDelete(LAST_USED_ACCOUNT_ID) }
            options.firstOrNull { it.name == "application.lastusedtransferaccountid" && !it.value.isNullOrBlank() }
                ?.let { data[LAST_USED_TRANSFER_ACCOUNT_ID] = it.value!! }
                ?: run { data.safeDelete(LAST_USED_TRANSFER_ACCOUNT_ID) }

            options.firstOrNull { it.name == "application.accountsorder" && !it.value.isNullOrBlank() }
                ?.let { data[ACCOUNTS_ORDER] = it.value!!.uppercase() }
                ?: run { data.safeDelete(ACCOUNTS_ORDER) }
            options.firstOrNull { it.name == "application.budgetsorder" && !it.value.isNullOrBlank() }
                ?.let { data[BUDGETS_ORDER] = it.value!!.uppercase() }
                ?: run { data.safeDelete(BUDGETS_ORDER) }
            options.firstOrNull { it.name == "application.viewclosedaccount" && !it.value.isNullOrBlank() }
                ?.let { data[SHOW_CLOSED_ACCOUNTS] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(SHOW_CLOSED_ACCOUNTS) }
            options.firstOrNull { it.name == "application.viewgroupsofaccounts" && !it.value.isNullOrBlank() }
                ?.let { data[VIEW_GROUPS_OF_ACCOUNTS] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(VIEW_GROUPS_OF_ACCOUNTS) }

            options.firstOrNull { it.name == "application.qrcodescanvisible" && !it.value.isNullOrBlank() }
                ?.let { data[QRCODE_SCAN_ICON_VISIBLE] = java.lang.Boolean.parseBoolean(it.value) }
                ?: run { data.safeDelete(QRCODE_SCAN_ICON_VISIBLE) }
        }
    }

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

    override suspend fun setTheme(value: Theme) {
        _preferences.edit { it[APP_THEME] = value.name }
    }

    override val themeFlow: Flow<Theme> = _preferences.data
        .map { it[APP_THEME] ?: "System" }
        .map { Theme.fromString(it) }

    override suspend fun setUseDynamicColor(value: Boolean) {
        _preferences.edit { it[USE_DYNAMIC_COLOR] = value }
    }

    override val useDynamicColorFlow: Flow<Boolean> = _preferences.data
        .map { it[USE_DYNAMIC_COLOR] ?: true }

    override suspend fun setLanguage(value: String) {
        _preferences.edit { it[APP_LANGUAGE] = value }
    }

    override val languageFlow: Flow<String> = _preferences.data
        .map { it[APP_LANGUAGE] ?: "System" }

    override suspend fun setYearlyDashboardValues(value: Boolean) {
        _preferences.edit { it[SHOW_YEARLY_VALUES_ON_DASHBOARD] = value }
    }

    override val yearlyDashboardValuesFlow: Flow<Boolean> = _preferences.data
        .map { it[SHOW_YEARLY_VALUES_ON_DASHBOARD] ?: false }

    override suspend fun setYearlyDashboardValuesMonth(value: Int) {
        _preferences.edit { it[YEARLY_VALUES_ON_DASHBOARD_MONTH] = value }
    }

    override val yearlyDashboardValuesMonthFlow: Flow<Int> = _preferences.data
        .map { it[YEARLY_VALUES_ON_DASHBOARD_MONTH] ?: 0 }

    override suspend fun setExtendedPreferences(value: Boolean) {
        _preferences.edit { it[APP_EXTENDED_PREFERENCES] = value }
    }

    override val extendedPreferencesFlow: Flow<Boolean> = _preferences.data
        .map { it[APP_EXTENDED_PREFERENCES] ?: false }

    override suspend fun setTransactionOperations(value: TransactionOperations) {
        _preferences.edit { it[TRANSACTION_OPERATIONS] = value.value }
    }

    override val transactionOperationsFlow: Flow<TransactionOperations> = _preferences.data
        .map { it[TRANSACTION_OPERATIONS] ?: TransactionOperations.DefaultSet.value }
        .map { TransactionOperations(it) }

    override suspend fun setLastUsedCategoryId(value: Uuid?) {
        _preferences.edit {
            if (value != null && value.isNotEmpty())
                it[LAST_USED_CATEGORY_ID] = value.asString()
            else
                it.safeDelete(LAST_USED_CATEGORY_ID)
        }
    }

    override val lastUsedCategoryIdFlow: Flow<Uuid?> = _preferences.data
        .map { it[LAST_USED_CATEGORY_ID] }
        .map { it?.toUUID() }

    override suspend fun setLastUsedTransferAccountId(value: Uuid?) {
        _preferences.edit {
            if (value != null && value.isNotEmpty())
                it[LAST_USED_TRANSFER_ACCOUNT_ID] = value.asString()
            else
                it.safeDelete(LAST_USED_TRANSFER_ACCOUNT_ID)
        }
    }

    override val lastUsedTransferAccountIdFlow: Flow<Uuid?> = _preferences.data
        .map { it[LAST_USED_TRANSFER_ACCOUNT_ID] }
        .map { it?.toUUID() }

    override suspend fun setLastUsedAccountId(value: Uuid?) {
        _preferences.edit {
            if (value != null && value.isNotEmpty())
                it[LAST_USED_ACCOUNT_ID] = value.asString()
            else
                it.safeDelete(LAST_USED_ACCOUNT_ID)
        }
    }

    override val lastUsedAccountIdFlow: Flow<Uuid?> = _preferences.data
        .map { it[LAST_USED_ACCOUNT_ID] }
        .map { it?.toUUID() }

    override suspend fun setLastUsedProjectId(value: Uuid?) {
        _preferences.edit {
            if (value != null && value.isNotEmpty())
                it[LAST_USED_PROJECT_ID] = value.asString()
            else
                it.safeDelete(LAST_USED_PROJECT_ID)
        }
    }

    override val lastUsedProjectIdFlow: Flow<Uuid?> = _preferences.data
        .map { it[LAST_USED_PROJECT_ID] }
        .map { it?.toUUID() }

    override suspend fun setAccountsOrder(value: List<Uuid>) {
        _preferences.edit {
            if (value.isNotEmpty())
                it[ACCOUNTS_ORDER] = value.joinToString(",") { x -> x.asString() }
            else
                it.safeDelete(ACCOUNTS_ORDER)
        }
    }

    override val accountsOrderFlow: Flow<List<Uuid>> = _preferences.data
        .map { it[ACCOUNTS_ORDER] ?: "" }
        .map { valueString ->
            valueString
                .split(",".toRegex())
                .filter { it.isNotBlank() }
                .map { it.toUUID() }
        }

    override suspend fun setBudgetsOrder(value: List<Uuid>) {
        _preferences.edit {
            if (value.isNotEmpty())
                it[BUDGETS_ORDER] = value.joinToString(",") { x -> x.asString() }
            else
                it.safeDelete(BUDGETS_ORDER)
        }
    }

    override val budgetsOrderFlow: Flow<List<Uuid>> = _preferences.data
        .map { it[BUDGETS_ORDER] ?: "" }
        .map { valueString ->
            valueString
                .split(",".toRegex())
                .filter { it.isNotBlank() }
                .map { it.toUUID() }
        }

    override suspend fun setShowClosedAccounts(value: Boolean) {
        _preferences.edit { it[SHOW_CLOSED_ACCOUNTS] = value }
    }

    override val showClosedAccountsFlow: Flow<Boolean> = _preferences.data
        .map { it[SHOW_CLOSED_ACCOUNTS] ?: true }

    override suspend fun setShowAccountGroups(value: Boolean) {
        _preferences.edit { it[VIEW_GROUPS_OF_ACCOUNTS] = value }
    }

    override val showAccountGroupsFlow: Flow<Boolean> = _preferences.data
        .map { it[VIEW_GROUPS_OF_ACCOUNTS] ?: false }

    override suspend fun setShowQrScanIcon(value: Boolean) {
        _preferences.edit { it[QRCODE_SCAN_ICON_VISIBLE] = value }
    }

    override val showQrScanIconFlow: Flow<Boolean> = _preferences.data
        .map { it[QRCODE_SCAN_ICON_VISIBLE] ?: true }

    private companion object {
        val APP_THEME = stringPreferencesKey("app_theme")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SHOW_YEARLY_VALUES_ON_DASHBOARD =
            booleanPreferencesKey("yearly_values_on_dashboard")
        val YEARLY_VALUES_ON_DASHBOARD_MONTH =
            intPreferencesKey("yearly_values_on_dashboard_month")
        val APP_EXTENDED_PREFERENCES =
            booleanPreferencesKey("application_extended_preferences")
        val TRANSACTION_OPERATIONS = intPreferencesKey("transaction_operations")

        val LAST_USED_ACCOUNT_ID = stringPreferencesKey("last_used_account_id")
        val LAST_USED_CATEGORY_ID = stringPreferencesKey("last_used_category_id")
        val LAST_USED_TRANSFER_ACCOUNT_ID = stringPreferencesKey("last_used_transfer_account_id")
        val LAST_USED_PROJECT_ID = stringPreferencesKey("last_used_project_id")

        val ACCOUNTS_ORDER = stringPreferencesKey("accounts_order")
        val BUDGETS_ORDER = stringPreferencesKey("budgets_order")
        val SHOW_CLOSED_ACCOUNTS = booleanPreferencesKey("show_closed_accounts")
        val VIEW_GROUPS_OF_ACCOUNTS = booleanPreferencesKey("view_groups_of_accounts")

        val QRCODE_SCAN_ICON_VISIBLE = booleanPreferencesKey("qrcode_scan_icon_visible")

        const val APP_PREFS_NAME = "ApplicationPreferences"
    }
}
