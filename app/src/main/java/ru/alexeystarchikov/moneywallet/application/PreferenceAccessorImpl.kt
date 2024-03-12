package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.decrypt
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.encrypt
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.regex.Pattern

class PreferenceAccessorImpl(
    context: Context,
    private val appTracerConfigurator: AppTracerConfigurator
) : PreferenceAccessor,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val _preferences = PreferenceManager.getDefaultSharedPreferences(context)

    // Security
    private val _passwordProtectionFlow = MutableStateFlow(0)
    private val _passwordPinFlow = MutableStateFlow(0)
    private val _useBiometricFlow = MutableStateFlow(0)
    private val _protectQuickInputFlow = MutableStateFlow(0)
    private val _lockInBackgroundFlow = MutableStateFlow(0)

    // Application
    private val _themeFlow = MutableStateFlow(0)
    private val _languageFlow = MutableStateFlow(0)
    private val _yearlyDashboardValuesFlow = MutableStateFlow(0)
    private val _extendedPreferencesFlow = MutableStateFlow(0)

    // Transactions
    private val _preserveDecimalsFlow = MutableStateFlow(0)
    private val _showTimeFlow = MutableStateFlow(0)
    private val _dateFormatFlow = MutableStateFlow(0)
    private val _transactionAutoFillFlow = MutableStateFlow(0)
    private val _autoFillingFieldsFlow = MutableStateFlow(0)
    private val _autoCorrectAmountFlow = MutableStateFlow(0)
    private val _useLocationByDefaultFlow = MutableStateFlow(0)
    private val _activateCategorySearchFlow = MutableStateFlow(0)
    private val _activateReceiverSearchFlow = MutableStateFlow(0)
    private val _activateProjectSearchFlow = MutableStateFlow(0)
    private val _useContactsFlow = MutableStateFlow(0)
    private val _generateTransactionNumberFlow = MutableStateFlow(0)
    private val _showQrScanIconFlow = MutableStateFlow(0)
    private val _fillSplitsFromReceiptFlow = MutableStateFlow(0)
    private val _fnsLoginFlow = MutableStateFlow(0)
    private val _fnsPasswordFlow = MutableStateFlow(0)

    // Confirmations
    private val _exitConfirmationFlow = MutableStateFlow(0)
    private val _scheduledTransactionExecutionFlow = MutableStateFlow(0)
    private val _confirmChangesCancellationFlow = MutableStateFlow(0)

    // Database
    private val _autoBackupFlow = MutableStateFlow(0)
    private val _autoBackupPeriodFlow = MutableStateFlow(0)
    private val _autoRunDatabaseCheckFlow = MutableStateFlow(0)
    private val _resetDatabaseSettingsFlow = MutableStateFlow(0)

    // Sync
    private val _authProviderFlow = MutableStateFlow(0)
    private val _syncEnabledFlow = MutableStateFlow(0)
    private val _autoSyncEnabledFlow = MutableStateFlow(0)
    private val _autoSyncPeriodFlow = MutableStateFlow(0)
    private val _autoSyncWifiOnlyFlow = MutableStateFlow(0)
    private val _syncShowResultsFlow = MutableStateFlow(0)
    private val _showSyncNotificationsWithResultsOnlyFlow = MutableStateFlow(0)

    // Analytics
    private val _crashReportsFlow = MutableStateFlow(0)
    private val _autoSendCrashReportsFlow = MutableStateFlow(0)
    private val _sendAnalyticsFlow = MutableStateFlow(0)

    // Runtime - Accounts
    private val _accountsOrderFlow = MutableStateFlow(0)
    private val _showClosedAccountsFlow = MutableStateFlow(0)
    private val _showAccountGroupsFlow = MutableStateFlow(0)

    private val _proVersionStatusFlow = MutableStateFlow(0)

    // Shared data
    private val _sharedDataEnabledFlow = MutableStateFlow(0)
    private val _sharedDataDeviceNameFlow = MutableStateFlow(0)
    private val _sharedDataSubscribersFlow = MutableStateFlow(0)

    override val isRussian: Boolean
        get() = Locale.getDefault().language == "ru" || Locale.getDefault().country == "ru"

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

    override var extendedPreferences: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.APP_EXTENDED_PREFERENCES, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.APP_EXTENDED_PREFERENCES, value)
            }
        }
    override val extendedPreferencesFlow: Flow<Boolean>
        get() = _extendedPreferencesFlow.map { extendedPreferences }

    override var preserveDecimals: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.PRESERVE_DECIMALS, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.PRESERVE_DECIMALS, value)
            }
        }
    override val preserveDecimalsFlow: Flow<Boolean>
        get() = _preserveDecimalsFlow.map { preserveDecimals }

    override var showTime: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SHOW_TRANSACTION_TIME, value)
            }
        }
    override val showTimeFlow: Flow<Boolean>
        get() = _showTimeFlow.map { showTime }

    override var dateFormat: String
        get() = _preferences.getString(PreferencesHelper.TRANSACTION_DATE_FORMAT, "dd/MM")
            ?: "dd/MM"
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.TRANSACTION_DATE_FORMAT, value)
            }
        }
    override val dateFormatFlow: Flow<String>
        get() = _dateFormatFlow.map { dateFormat }

    override val timeFormat: String
        get() = "HH:mm"

    override var transactionAutoFill: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.TRANSACTION_AUTO_FILL, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.TRANSACTION_AUTO_FILL, value)
            }
        }
    override val transactionAutoFillFlow: Flow<Boolean>
        get() = _transactionAutoFillFlow.map { transactionAutoFill }

    override var autoFillingFields: String?
        get() = _preferences.getString(PreferencesHelper.AUTO_FILLING_FIELDS, null)
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.AUTO_FILLING_FIELDS, value)
            }
        }
    override val autoFillingFieldsFlow: Flow<String?>
        get() = _autoFillingFieldsFlow.map { autoFillingFields }

    override var autoCorrectAmount: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.TRANSACTION_AUTO_CORRECT_AMOUNT, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.TRANSACTION_AUTO_CORRECT_AMOUNT, value)
            }
        }
    override val autoCorrectAmountFlow: Flow<Boolean>
        get() = _autoCorrectAmountFlow.map { autoCorrectAmount }

    override var useLocationByDefault: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.USE_LOCATION_BY_DEFAULT, value)
            }
        }
    override val useLocationByDefaultFlow: Flow<Boolean>
        get() = _useLocationByDefaultFlow.map { useLocationByDefault }

    override var activateReceiverSearch: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.ACTIVATE_RECEIVER_SEARCH, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.ACTIVATE_RECEIVER_SEARCH, value)
            }
        }
    override val activateReceiverSearchFlow: Flow<Boolean>
        get() = _activateReceiverSearchFlow.map { activateReceiverSearch }

    override var activateCategorySearch: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.ACTIVATE_CATEGORY_SEARCH, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.ACTIVATE_CATEGORY_SEARCH, value)
            }
        }
    override val activateCategorySearchFlow: Flow<Boolean>
        get() = _activateCategorySearchFlow.map { activateCategorySearch }

    override var activateProjectSearch: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.ACTIVATE_PROJECT_SEARCH, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.ACTIVATE_PROJECT_SEARCH, value)
            }
        }
    override val activateProjectSearchFlow: Flow<Boolean>
        get() = _activateProjectSearchFlow.map { activateProjectSearch }

    override var useContacts: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.USE_CONTACTS, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.USE_CONTACTS, value)
            }
        }
    override val useContactsFlow: Flow<Boolean>
        get() = _useContactsFlow.map { useContacts }

    override var generateTransactionNumber: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER, value)
            }
        }
    override val generateTransactionNumberFlow: Flow<Boolean>
        get() = _generateTransactionNumberFlow.map { generateTransactionNumber }

    override var showQrScanIcon: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.QRCODE_SCAN_ICON_VISIBLE, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.QRCODE_SCAN_ICON_VISIBLE, value)
            }
        }
    override val showQrScanIconFlow: Flow<Boolean>
        get() = _showQrScanIconFlow.map { showQrScanIcon }

    override var fillSplitsFromReceipt: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.FILL_SPLIT_FROM_RECEIPT, value)
            }
        }
    override val fillSplitsFromReceiptFlow: Flow<Boolean>
        get() = _fillSplitsFromReceiptFlow.map { fillSplitsFromReceipt }

    override var fnsLogin: String?
        get() = _preferences.getString(PreferencesHelper.FNS_LK_LOGIN, null)?.decrypt()
        set(value) {
            _preferences.edit {
                value
                    ?.let { putString(PreferencesHelper.FNS_LK_LOGIN, it.encrypt()) }
                    ?: run { remove(PreferencesHelper.FNS_LK_LOGIN) }
            }
        }
    override val fnsLoginFlow: Flow<String?>
        get() = _fnsLoginFlow.map { fnsLogin }

    override var fnsPassword: String?
        get() = _preferences.getString(PreferencesHelper.FNS_LK_PASSWORD, null)?.decrypt()
        set(value) {
            _preferences.edit {
                value
                    ?.let { putString(PreferencesHelper.FNS_LK_PASSWORD, it.encrypt()) }
                    ?: run { remove(PreferencesHelper.FNS_LK_PASSWORD) }
            }
        }
    override val fnsPasswordFlow: Flow<String?>
        get() = _fnsPasswordFlow.map { fnsPassword }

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

    override var exitConfirmation: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.APP_EXIT_CONFIRMATION, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.APP_EXIT_CONFIRMATION, value)
            }
        }
    override val exitConfirmationFlow: Flow<Boolean>
        get() = _exitConfirmationFlow.map { exitConfirmation }

    override var scheduledTransactionExecution: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION, value)
            }
        }
    override val scheduledTransactionExecutionFlow: Flow<Boolean>
        get() = _scheduledTransactionExecutionFlow.map { scheduledTransactionExecution }

    override var confirmChangesCancellation: Boolean
        get() = _preferences.getBoolean(
            PreferencesHelper.TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION,
            true
        )
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION, value)
            }
        }
    override val confirmChangesCancellationFlow: Flow<Boolean>
        get() = _confirmChangesCancellationFlow.map { confirmChangesCancellation }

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
                    remove(PreferencesHelper.AUTORUN_DATABASE_CHECK)
                else
                    putString(PreferencesHelper.AUTORUN_DATABASE_CHECK, value)
            }
        }
    override val resetDatabaseSettingsFlow: Flow<String?>
        get() = _resetDatabaseSettingsFlow.map { resetDatabaseSettings }

    override var crashReports: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.CRASH_REPORTS_ENABLED, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.CRASH_REPORTS_ENABLED, value)
            }
            appTracerConfigurator.setCrashReportEnabled(value)
        }
    override val crashReportsFlow: Flow<Boolean>
        get() = _crashReportsFlow.map { crashReports }

    override var autoSendCrashReports: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.CRASH_REPORTS_AUTO_SEND, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.CRASH_REPORTS_AUTO_SEND, value)
            }
            appTracerConfigurator.autoSendCrashReports(value)
        }
    override val autoSendCrashReportsFlow: Flow<Boolean>
        get() = _autoSendCrashReportsFlow.map { autoSendCrashReports }

    override var sendAnalytics: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.ANALYTICS_ENABLED, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.ANALYTICS_ENABLED, value)
            }
            appTracerConfigurator.setAnalyticsEnabled(value)
        }
    override val sendAnalyticsFlow: Flow<Boolean>
        get() = _sendAnalyticsFlow.map { sendAnalytics }

    override val proVersionStatus: PurchaseStatus
        get() {
            if (BuildConfig.DEBUG) return PurchaseStatus.Purchased

            val calendar = Calendar.getInstance(Locale.getDefault())
            calendar.add(Calendar.DATE, -7)
            val weekAgo = calendar.time.time

            //No check timestamp or last time checked is more than a week ago
            if (!_preferences.contains(PreferencesHelper.PRO_VERSION_AVAILABILITY) ||
                !_preferences.contains(PreferencesHelper.PRO_VERSION_LAST_CHECK)
                || ((_preferences.getLong(
                    PreferencesHelper.PRO_VERSION_LAST_CHECK,
                    0
                ) - weekAgo) < 0)
            ) return PurchaseStatus.Unknown

            return if (_preferences.getBoolean(
                    PreferencesHelper.PRO_VERSION_AVAILABILITY,
                    false
                )
            ) PurchaseStatus.Purchased else PurchaseStatus.NotPurchased
        }
    override val proVersionStatusFlow: Flow<PurchaseStatus>
        get() = _proVersionStatusFlow.map { proVersionStatus }

    override val isProVersion: Boolean
        get() = proVersionStatus == PurchaseStatus.Purchased
    override val isProVersionFlow: Flow<Boolean>
        get() = _proVersionStatusFlow.map { proVersionStatus == PurchaseStatus.Purchased }

    override fun fulfillProVersion(fulfilled: Boolean) {
        _preferences.edit {
            putBoolean(PreferencesHelper.PRO_VERSION_AVAILABILITY, fulfilled)
            if (fulfilled)
                putLong(PreferencesHelper.PRO_VERSION_LAST_CHECK, Date().time)
            else
                remove(PreferencesHelper.PRO_VERSION_LAST_CHECK)
        }
    }

    override var lastUsedCategoryId: UUID
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_CATEGORY_ID)
        set(value) {
            _preferences.edit {
                putUUID(PreferencesHelper.LAST_USED_CATEGORY_ID, value)
            }
        }

    override fun resetLastUsedCategory() =
        _preferences.edit { remove(PreferencesHelper.LAST_USED_CATEGORY_ID) }

    override var lastUsedTransferAccountId: UUID
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_TRANSFER_ACCOUNT_ID)
        set(value) {
            _preferences.edit {
                putUUID(PreferencesHelper.LAST_USED_TRANSFER_ACCOUNT_ID, value)
            }
        }

    override fun resetLastUsedTransferAccount() =
        _preferences.edit { remove(PreferencesHelper.LAST_USED_TRANSFER_ACCOUNT_ID) }

    override var lastUsedAccountId: UUID
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_ACCOUNT_ID)
        set(value) {
            _preferences.edit {
                putUUID(PreferencesHelper.LAST_USED_ACCOUNT_ID, value)
            }
        }

    override fun resetLastUsedAccount() =
        _preferences.edit { remove(PreferencesHelper.LAST_USED_ACCOUNT_ID) }

    override var lastUsedProjectId: UUID
        get() = _preferences.getUUID(PreferencesHelper.LAST_USED_PROJECT_ID)
        set(value) = _preferences.edit { putUUID(PreferencesHelper.LAST_USED_PROJECT_ID, value) }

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
    override val accountsOrderFlow: Flow<List<UUID>>
        get() = _accountsOrderFlow.map { accountsOrder }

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

    override var showClosedAccounts: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, true)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SHOW_CLOSED_ACCOUNTS, value)
            }
            appTracerConfigurator.setAnalyticsEnabled(value)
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

    override var exportDateFormat: String
        get() = _preferences.getString(
            PreferencesHelper.EXPORT_DATE_FORMAT,
            SimpleDateFormat.getDateInstance().toString()
        ) ?: SimpleDateFormat.getDateInstance().toString()
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.EXPORT_DATE_FORMAT, value)
            }
        }

    override var exportDecimalSeparator: String
        get() = _preferences.getString(
            PreferencesHelper.EXPORT_DECIMAL_SEPARATOR,
            DecimalFormatSymbols.getInstance().decimalSeparator.toString()
        ) ?: DecimalFormatSymbols.getInstance().decimalSeparator.toString()
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.EXPORT_DECIMAL_SEPARATOR, value)
            }
        }

    override var exportGroupSeparator: String
        get() = _preferences.getString(
            PreferencesHelper.EXPORT_GROUP_SEPARATOR,
            DecimalFormatSymbols.getInstance().groupingSeparator.toString()
        ) ?: DecimalFormatSymbols.getInstance().groupingSeparator.toString()
        set(value) {
            _preferences.edit {
                putString(PreferencesHelper.EXPORT_GROUP_SEPARATOR, value)
            }
        }

    override var exportFieldsOrder: String?
        get() = _preferences.getString(PreferencesHelper.EXPORT_FIELDS_ORDER, null)
        set(value) {
            _preferences.edit {
                if (!value.isNullOrBlank())
                    putString(PreferencesHelper.EXPORT_FIELDS_ORDER, value)
                else
                    remove(PreferencesHelper.EXPORT_FIELDS_ORDER)
            }
        }

    override var sharedDataEnabled: Boolean
        get() = _preferences.getBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false)
        set(value) {
            _preferences.edit {
                putBoolean(PreferencesHelper.SHARED_DATA_ENABLED, value)
            }
        }
    override val sharedDataEnabledFlow: Flow<Boolean>
        get() = _sharedDataEnabledFlow.map { sharedDataEnabled }

    override var sharedDataDeviceName: String?
        get() = _preferences.getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, null)
        set(value) {
            _preferences.edit {
                if (value.isNullOrEmpty())
                    remove(PreferencesHelper.SHARED_DATA_DEVICE_NAME)
                else
                    putString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, value)
            }
        }
    override val sharedDataDeviceNameFlow: Flow<String?>
        get() = _sharedDataDeviceNameFlow.map { sharedDataDeviceName }

    override var sharedDataSubscribers: List<String>
        get() = _preferences.getString(PreferencesHelper.SHARED_DATA_SUBSCRIBERS, null)?.split(
            Pattern.quote(",").toRegex()
        ) ?: emptyList()
        set(value) {
            _preferences.edit {
                if (value.isNotEmpty())
                    putString(PreferencesHelper.SHARED_DATA_SUBSCRIBERS, value.joinToString(","))
                else
                    remove(PreferencesHelper.SHARED_DATA_SUBSCRIBERS)
            }
        }
    override val sharedDataSubscribersFlow: Flow<List<String>>
        get() = _sharedDataSubscribersFlow.map { sharedDataSubscribers }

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
            PreferencesHelper.APP_THEME -> _themeFlow.update { it + 1 }
            PreferencesHelper.APP_LANGUAGE -> _languageFlow.update { it + 1 }
            PreferencesHelper.APP_EXTENDED_PREFERENCES -> _extendedPreferencesFlow.update { it + 1 }
            PreferencesHelper.SHOW_YEARLY_VALUES_ON_DASHBOARD -> _yearlyDashboardValuesFlow.update { it + 1 }
            PreferencesHelper.PRESERVE_DECIMALS -> _preserveDecimalsFlow.update { it + 1 }
            PreferencesHelper.TRANSACTION_DATE_FORMAT -> _dateFormatFlow.update { it + 1 }
            PreferencesHelper.TRANSACTION_AUTO_FILL -> _transactionAutoFillFlow.update { it + 1 }
            PreferencesHelper.AUTO_FILLING_FIELDS -> _autoFillingFieldsFlow.update { it + 1 }
            PreferencesHelper.TRANSACTION_AUTO_CORRECT_AMOUNT -> _autoCorrectAmountFlow.update { it + 1 }
            PreferencesHelper.USE_LOCATION_BY_DEFAULT -> _useLocationByDefaultFlow.update { it + 1 }
            PreferencesHelper.ACTIVATE_RECEIVER_SEARCH -> _activateReceiverSearchFlow.update { it + 1 }
            PreferencesHelper.ACTIVATE_CATEGORY_SEARCH -> _activateCategorySearchFlow.update { it + 1 }
            PreferencesHelper.ACTIVATE_PROJECT_SEARCH -> _activateProjectSearchFlow.update { it + 1 }
            PreferencesHelper.USE_CONTACTS -> _useContactsFlow.update { it + 1 }
            PreferencesHelper.AUTO_GENERATE_TRANSACTION_NUMBER -> _generateTransactionNumberFlow.update { it + 1 }
            PreferencesHelper.QRCODE_SCAN_ICON_VISIBLE -> _showQrScanIconFlow.update { it + 1 }
            PreferencesHelper.FILL_SPLIT_FROM_RECEIPT -> _fillSplitsFromReceiptFlow.update { it + 1 }
            PreferencesHelper.FNS_LK_LOGIN -> _fnsLoginFlow.update { it + 1 }
            PreferencesHelper.FNS_LK_PASSWORD -> _fnsPasswordFlow.update { it + 1 }
            PreferencesHelper.APP_EXIT_CONFIRMATION -> _exitConfirmationFlow.update { it + 1 }
            PreferencesHelper.AUTH_PROVIDER -> _authProviderFlow.update { it + 1 }
            PreferencesHelper.SYNC_ENABLED -> _syncEnabledFlow.update { it + 1 }
            PreferencesHelper.AUTO_SYNC -> _autoSyncEnabledFlow.update { it + 1 }
            PreferencesHelper.AUTO_SYNC_PERIOD -> _autoSyncPeriodFlow.update { it + 1 }
            PreferencesHelper.AUTO_SYNC_WIFI_ONLY -> _autoSyncWifiOnlyFlow.update { it + 1 }
            PreferencesHelper.SYNC_SHOW_RESULTS -> _syncShowResultsFlow.update { it + 1 }
            PreferencesHelper.SYNC_SHOW_WITH_RESULTS_ONLY -> _showSyncNotificationsWithResultsOnlyFlow.update { it + 1 }
            PreferencesHelper.SCHEDULE_EXECUTION_CONFIRMATION -> _scheduledTransactionExecutionFlow.update { it + 1 }
            PreferencesHelper.TRANSACTION_CHANGES_CANCELLATION_CONFIRMATION -> _confirmChangesCancellationFlow.update { it + 1 }
            PreferencesHelper.DATABASE_AUTO_BACKUP -> _autoBackupFlow.update { it + 1 }
            PreferencesHelper.DATABASE_AUTO_BACKUP_PERIOD -> _autoBackupPeriodFlow.update { it + 1 }
            PreferencesHelper.AUTORUN_DATABASE_CHECK -> _autoRunDatabaseCheckFlow.update { it + 1 }
            PreferencesHelper.RESET_DATABASE_SETTINGS -> _resetDatabaseSettingsFlow.update { it + 1 }
            PreferencesHelper.CRASH_REPORTS_ENABLED -> _crashReportsFlow.update { it + 1 }
            PreferencesHelper.CRASH_REPORTS_AUTO_SEND -> _autoSendCrashReportsFlow.update { it + 1 }
            PreferencesHelper.ANALYTICS_ENABLED -> _sendAnalyticsFlow.update { it + 1 }
            PreferencesHelper.SHOW_CLOSED_ACCOUNTS -> _showClosedAccountsFlow.update { it + 1 }
            PreferencesHelper.ACCOUNTS_ORDER -> _accountsOrderFlow.update { it + 1 }
            PreferencesHelper.VIEW_GROUPS_OF_ACCOUNTS -> _showAccountGroupsFlow.update { it + 1 }
            PreferencesHelper.PRO_VERSION_AVAILABILITY, PreferencesHelper.PRO_VERSION_LAST_CHECK -> _proVersionStatusFlow.update { it + 1 }
            PreferencesHelper.SHARED_DATA_ENABLED -> _sharedDataEnabledFlow.update { it + 1 }
            PreferencesHelper.SHARED_DATA_DEVICE_NAME -> _sharedDataDeviceNameFlow.update { it + 1 }
            PreferencesHelper.SHARED_DATA_SUBSCRIBERS -> _sharedDataSubscribersFlow.update { it + 1 }
        }
    }
}
