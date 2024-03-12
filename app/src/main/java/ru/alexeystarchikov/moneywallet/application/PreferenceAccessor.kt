package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.domain.PurchaseStatus
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import java.util.UUID

interface PreferenceAccessor {
    val isRussian: Boolean

    // Security
    var passwordProtection: Boolean
    val passwordProtectionFlow: Flow<Boolean>
    var passwordPin: String
    val passwordPinFlow: Flow<String>
    var useBiometric: Boolean
    val useBiometricFlow: Flow<Boolean>
    var protectQuickInput: Boolean
    val protectQuickInputFlow: Flow<Boolean>
    var lockInBackground: Boolean
    val lockInBackgroundFlow: Flow<Boolean>

    // Application
    var theme: Theme
    val themeFlow: Flow<Theme>
    var language: String
    val languageFlow: Flow<String>
    var yearlyDashboardValues: Boolean
    val yearlyDashboardValuesFlow: Flow<Boolean>
    var extendedPreferences: Boolean
    val extendedPreferencesFlow: Flow<Boolean>

    // Transactions
    var preserveDecimals: Boolean
    val preserveDecimalsFlow: Flow<Boolean>
    var showTime: Boolean
    val showTimeFlow: Flow<Boolean>
    var dateFormat: String
    val dateFormatFlow: Flow<String>
    val timeFormat: String
    var transactionAutoFill: Boolean
    val transactionAutoFillFlow: Flow<Boolean>
    var autoFillingFields: String?
    val autoFillingFieldsFlow: Flow<String?>
    var autoCorrectAmount: Boolean
    val autoCorrectAmountFlow: Flow<Boolean>
    var useLocationByDefault: Boolean
    val useLocationByDefaultFlow: Flow<Boolean>
    var activateReceiverSearch: Boolean
    val activateReceiverSearchFlow: Flow<Boolean>
    var activateCategorySearch: Boolean
    val activateCategorySearchFlow: Flow<Boolean>
    var activateProjectSearch: Boolean
    val activateProjectSearchFlow: Flow<Boolean>
    var useContacts: Boolean
    val useContactsFlow: Flow<Boolean>
    var generateTransactionNumber: Boolean
    val generateTransactionNumberFlow: Flow<Boolean>

    // QR
    var showQrScanIcon: Boolean
    val showQrScanIconFlow: Flow<Boolean>
    var fillSplitsFromReceipt: Boolean
    val fillSplitsFromReceiptFlow: Flow<Boolean>
    var fnsLogin: String?
    val fnsLoginFlow: Flow<String?>
    var fnsPassword: String?
    val fnsPasswordFlow: Flow<String?>

    // Confirmations
    var exitConfirmation: Boolean
    val exitConfirmationFlow: Flow<Boolean>
    var scheduledTransactionExecution: Boolean
    val scheduledTransactionExecutionFlow: Flow<Boolean>
    var confirmChangesCancellation: Boolean
    val confirmChangesCancellationFlow: Flow<Boolean>

    // Database
    var autoBackup: Boolean
    val autoBackupFlow: Flow<Boolean>
    var autoBackupPeriod: String
    val autoBackupPeriodFlow: Flow<String>
    var autoRunDatabaseCheck: Boolean
    val autoRunDatabaseCheckFlow: Flow<Boolean>
    var resetDatabaseSettings: String?
    val resetDatabaseSettingsFlow: Flow<String?>

    // Sync
    var authProvider: AuthProvider
    val authProviderFlow: Flow<AuthProvider>
    var syncEnabled: Boolean
    val syncEnabledFlow: Flow<Boolean>
    var autoSyncEnabled: Boolean
    val autoSyncEnabledFlow: Flow<Boolean>
    var autoSyncPeriod: SyncPeriod
    val autoSyncPeriodFlow: Flow<SyncPeriod>
    var autoSyncWifiOnly: Boolean
    val autoSyncWifiOnlyFlow: Flow<Boolean>
    var syncShowResults: Boolean
    val syncShowResultsFlow: Flow<Boolean>
    var showSyncNotificationsWithResultsOnly: Boolean
    val showSyncNotificationsWithResultsOnlyFlow: Flow<Boolean>

    val proVersionStatus: PurchaseStatus
    val proVersionStatusFlow: Flow<PurchaseStatus>
    val isProVersion: Boolean
    val isProVersionFlow: Flow<Boolean>
    fun fulfillProVersion(fulfilled: Boolean)

    var lastUsedCategoryId: UUID
    fun resetLastUsedCategory()
    var lastUsedTransferAccountId: UUID
    fun resetLastUsedTransferAccount()
    var lastUsedAccountId: UUID
    fun resetLastUsedAccount()
    var lastUsedProjectId: UUID
    var accountsOrder: List<UUID>
    val accountsOrderFlow: Flow<List<UUID>>
    var budgetsOrder: List<UUID>
    var showClosedAccounts: Boolean
    val showClosedAccountsFlow: Flow<Boolean>
    var showAccountGroups: Boolean
    val showAccountGroupsFlow: Flow<Boolean>

    var exportDateFormat: String
    var exportDecimalSeparator: String
    var exportGroupSeparator: String
    var exportFieldsOrder: String?

    // Analytics
    var crashReports: Boolean
    val crashReportsFlow: Flow<Boolean>
    var autoSendCrashReports: Boolean
    val autoSendCrashReportsFlow: Flow<Boolean>
    var sendAnalytics: Boolean
    val sendAnalyticsFlow: Flow<Boolean>

    // Shared Data
    var sharedDataEnabled: Boolean
    val sharedDataEnabledFlow: Flow<Boolean>
    var sharedDataDeviceName: String?
    val sharedDataDeviceNameFlow: Flow<String?>
    var sharedDataSubscribers: List<String>
    val sharedDataSubscribersFlow: Flow<List<String>>
}
