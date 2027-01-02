package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.domain.PreferenceRollback
import ru.alexeystarchikov.moneywallet.domain.prepareRollback
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.safeDelete
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Option
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardChartMode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.models.Theme
import kotlin.uuid.Uuid

class ApplicationPreferenceAccessorImpl(
    dataStoreFactory: DataStoreFactory,
    private val platform: Platform,
    private val crashLogger: CrashLogger
) : ApplicationPreferenceAccessor {
    private val _preferences = dataStoreFactory.create(APP_PREFS_NAME)

    override suspend fun backup(): List<Option> {
        val data = _preferences.data.first()
        return listOfNotNull(
            data[APP_THEME]?.let {
                Option("application.theme", it)
            },
            data[USE_DYNAMIC_COLOR]?.let {
                Option("application.usedynamiccolor", it.toString())
            },
            data[APP_LANGUAGE]?.let {
                if (it != "System")
                    Option("application.currentlanguage", it)
                else
                    null
            },
            data[YEARLY_VALUES_ON_DASHBOARD_MONTH]?.let {
                Option("application.yearlyvaluesondashboardmonth", it.toString())
            },
            data[TRANSACTION_OPERATIONS]?.let {
                Option("application.transactionoperations", it.toString())
            },
            data[APPLY_DATE_ON_SELECTION]?.let {
                Option("application.applydateonselection", it.toString())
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
                Option("application.viewclosedaccount", it.toString())
            },
            data[VIEW_GROUPS_OF_ACCOUNTS]?.let {
                Option("application.viewgroupsofaccounts", it.toString())
            },
        )
    }

    override suspend fun prepareRollback(): List<PreferenceRollback> =
        listOf(_preferences.prepareRollback())

    override suspend fun restore(options: List<Option>) {
        _preferences.edit { data ->
            options.firstOrNull { it.name == "application.theme" && !it.value.isNullOrBlank() }
                ?.let { data[APP_THEME] = it.value!! }
                ?: run { data.safeDelete(APP_THEME) }
            options.firstOrNull { it.name == "application.usedynamiccolor" && !it.value.isNullOrBlank() }
                ?.let { data[USE_DYNAMIC_COLOR] = it.value.toBoolean() }
                ?: run { data -= USE_DYNAMIC_COLOR }
            options.firstOrNull { it.name == "application.currentlanguage" && !it.value.isNullOrBlank() && it.value != "System" }
                ?.let {
                    data[APP_LANGUAGE] = it.value!!
                }
                ?: run {
                    data -= APP_LANGUAGE
                }
            // Obsolete "yearly values on dashboard" toggle: Year is now a Dashboard period; old backups ignored
            data.safeDelete(SHOW_YEARLY_VALUES_ON_DASHBOARD)
            options.firstOrNull { it.name == "application.yearlyvaluesondashboardmonth" && !it.value.isNullOrBlank() }
                ?.let { data[YEARLY_VALUES_ON_DASHBOARD_MONTH] = it.value!!.toInt() }
                ?: run { data.safeDelete(YEARLY_VALUES_ON_DASHBOARD_MONTH) }
            options.firstOrNull { it.name == "application.transactionoperations" && !it.value.isNullOrBlank() }
                ?.let { data[TRANSACTION_OPERATIONS] = it.value!!.toInt() }
                ?: run { data.safeDelete(TRANSACTION_OPERATIONS) }
            options.firstOrNull { it.name == "application.applydateonselection" && !it.value.isNullOrBlank() }
                ?.let { data[APPLY_DATE_ON_SELECTION] = it.value.toBoolean() }
                ?: run { data.safeDelete(APPLY_DATE_ON_SELECTION) }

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
                ?.let { data[SHOW_CLOSED_ACCOUNTS] = it.value.toBoolean() }
                ?: run { data.safeDelete(SHOW_CLOSED_ACCOUNTS) }
            options.firstOrNull { it.name == "application.viewgroupsofaccounts" && !it.value.isNullOrBlank() }
                ?.let { data[VIEW_GROUPS_OF_ACCOUNTS] = it.value.toBoolean() }
                ?: run { data.safeDelete(VIEW_GROUPS_OF_ACCOUNTS) }
        }
    }

    override val isRussian: Boolean
        get() {
            return platform.language.equals("ru", true)
                    || platform.country.equals("ru", true)
                    || platform.language.equals("Russian", true)
                    || platform.country.equals("Russia", true)
        }

    override suspend fun setTheme(value: Theme) {
        _preferences.edit { it[APP_THEME] = value.name }
    }

    override val themeFlow: Flow<Theme> = _preferences.data
        .map { it[APP_THEME] ?: "System" }
        .map { Theme.fromString(it) }
        .catch {
            crashLogger.logError(it, "ApplicationPreferenceAccessorImpl.themeFlow")
            _preferences.edit { p -> p -= APP_THEME }
            emit(Theme.System)
        }

    override suspend fun setUseDynamicColor(value: Boolean) {
        _preferences.edit { it[USE_DYNAMIC_COLOR] = value }
    }

    override val useDynamicColorFlow: Flow<Boolean> = _preferences.data
        .map { it[USE_DYNAMIC_COLOR] ?: true }

    override suspend fun setLanguage(value: String?) {
        _preferences.edit {
            if (value.isNullOrBlank())
                it -= APP_LANGUAGE
            else
                it[APP_LANGUAGE] = value
        }
    }

    override val languageFlow: Flow<String> = _preferences.data
        .map { it[APP_LANGUAGE] ?: "System" }
        .catch {
            crashLogger.logError(it, "ApplicationPreferenceAccessorImpl.languageFlow")
            _preferences.edit { p -> p -= APP_LANGUAGE }
            emit("System")
        }

    override suspend fun setDashboardPeriod(value: DashboardPeriod) {
        _preferences.edit { it[DASHBOARD_PERIOD] = value.name }
    }

    override val dashboardPeriodFlow: Flow<DashboardPeriod> = _preferences.data
        .map { DashboardPeriod.fromName(it[DASHBOARD_PERIOD]) }

    override suspend fun setDashboardChartMode(value: DashboardChartMode) {
        _preferences.edit { it[DASHBOARD_CHART_MODE] = value.name }
    }

    override val dashboardChartModeFlow: Flow<DashboardChartMode> = _preferences.data
        .map { DashboardChartMode.fromName(it[DASHBOARD_CHART_MODE]) }

    override suspend fun setYearlyDashboardValuesMonth(value: Int) {
        _preferences.edit { it[YEARLY_VALUES_ON_DASHBOARD_MONTH] = value }
    }

    override val yearlyDashboardValuesMonthFlow: Flow<Int> = _preferences.data
        .map { it[YEARLY_VALUES_ON_DASHBOARD_MONTH] ?: 0 }
        .catch {
            crashLogger.logError(
                it,
                "ApplicationPreferenceAccessorImpl.yearlyDashboardValuesMonthFlow"
            )
            _preferences.edit { p -> p -= YEARLY_VALUES_ON_DASHBOARD_MONTH }
            emit(0)
        }

    override suspend fun setExtendedPreferences(value: Boolean) {
        _preferences.edit { it[APP_EXTENDED_PREFERENCES] = value }
    }

    override val extendedPreferencesFlow: Flow<Boolean> = _preferences.data
        .map { it[APP_EXTENDED_PREFERENCES] ?: false }

    override val applyDateOnSelectionFlow: Flow<Boolean> = _preferences.data
        .map { it[APPLY_DATE_ON_SELECTION] ?: false }

    override suspend fun setApplyDateOnSelection(value: Boolean) {
        _preferences.edit { it[APPLY_DATE_ON_SELECTION] = value }
    }

    override val listDetailFlow: Flow<Boolean> = _preferences.data
        .map { it[LIST_DETAIL] ?: true }

    override suspend fun setListDetail(value: Boolean) {
        _preferences.edit { it[LIST_DETAIL] = value }
    }

    override suspend fun setTransactionOperations(value: TransactionOperations) {
        _preferences.edit { it[TRANSACTION_OPERATIONS] = value.value }
    }

    override val transactionOperationsFlow: Flow<TransactionOperations> = _preferences.data
        .map { it[TRANSACTION_OPERATIONS] ?: TransactionOperations.DefaultSet.value }
        .map { TransactionOperations(it) }
        .catch {
            crashLogger.logError(
                it,
                "ApplicationPreferenceAccessorImpl.transactionOperationsFlow"
            )
            _preferences.edit { p -> p -= TRANSACTION_OPERATIONS }
            emit(TransactionOperations.DefaultSet)
        }

    override val version: Flow<String> = _preferences.data
        .map { it[APP_VERSION_TO_CHECK] ?: "" }

    override suspend fun setVersion(value: String) {
        _preferences.edit { it[APP_VERSION_TO_CHECK] = value }
    }

    override val whatsNewSeenVersionFlow: Flow<String?> = _preferences.data
        .map { it[WHATS_NEW_SEEN_VERSION] }

    override suspend fun setWhatsNewSeenVersion(value: String) {
        _preferences.edit { it[WHATS_NEW_SEEN_VERSION] = value }
    }

    override suspend fun readyToRestore() {
        _preferences.edit { it[NEED_RELOAD_KEY] = true }
    }

    override suspend fun isReadyToRestore(): Boolean =
        _preferences.data.first()[NEED_RELOAD_KEY] ?: false

    override suspend fun restoreDone() {
        _preferences.edit { it -= NEED_RELOAD_KEY }
    }

    override suspend fun setLastUsedCategoryId(value: Uuid?) {
        _preferences.edit {
            if (it.contains(LAST_USED_TRANSFER_ACCOUNT_ID))
                it -= LAST_USED_TRANSFER_ACCOUNT_ID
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
            if (it.contains(LAST_USED_CATEGORY_ID))
                it -= LAST_USED_CATEGORY_ID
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
        val APPLY_DATE_ON_SELECTION = booleanPreferencesKey("apply_date_on_selection")
        val LIST_DETAIL = booleanPreferencesKey("list_detail")
        val TRANSACTION_OPERATIONS = intPreferencesKey("transaction_operations")
        val DASHBOARD_PERIOD = stringPreferencesKey("dashboard_period")
        val DASHBOARD_CHART_MODE = stringPreferencesKey("dashboard_chart_mode")

        val LAST_USED_ACCOUNT_ID = stringPreferencesKey("last_used_account_id")
        val LAST_USED_CATEGORY_ID = stringPreferencesKey("last_used_category_id")
        val LAST_USED_TRANSFER_ACCOUNT_ID = stringPreferencesKey("last_used_transfer_account_id")
        val LAST_USED_PROJECT_ID = stringPreferencesKey("last_used_project_id")

        val ACCOUNTS_ORDER = stringPreferencesKey("accounts_order")
        val BUDGETS_ORDER = stringPreferencesKey("budgets_order")
        val SHOW_CLOSED_ACCOUNTS = booleanPreferencesKey("show_closed_accounts")
        val VIEW_GROUPS_OF_ACCOUNTS = booleanPreferencesKey("view_groups_of_accounts")

        val QRCODE_SCAN_ICON_VISIBLE = booleanPreferencesKey("qrcode_scan_icon_visible")

        val APP_VERSION_TO_CHECK = stringPreferencesKey("APP_VERSION_TO_CHECK")
        val WHATS_NEW_SEEN_VERSION = stringPreferencesKey("whats_new_seen_version")
        val NEED_RELOAD_KEY = booleanPreferencesKey(BuildKonfig.APPLICATION_ID + "_needReload")

        const val APP_PREFS_NAME = "ApplicationPreferences"
    }
}
