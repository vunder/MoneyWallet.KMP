package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Theme
import java.util.UUID

interface PreferenceAccessor {
    var theme: Theme
    val themeFlow: Flow<Theme>
    var language: String
    val languageFlow: Flow<String>
    var yearlyDashboardValues: Boolean
    val yearlyDashboardValuesFlow: Flow<Boolean>
    var extendedPreferences: Boolean
    val extendedPreferencesFlow: Flow<Boolean>
//    val appExitConfirmation: Boolean
//    val isQrCodeScanVisible: Boolean
//    var showHiddenAccounts: Boolean

    val preserveDecimals: Boolean
    val lastUsedAccountId: UUID
    val transactionDateFormat: String
    val showTransactionTime: Boolean
    val transactionTimeFormat: String
    val autogenerateTransactionNumber: Boolean
    var accountsOrder: List<UUID>
    var budgetsOrder: List<UUID>

//    var exportDateFormat: String
//    var exportDecimalSeparator: String
//    var exportGroupSeparator: String
//
//    val isFnsEnabled: Boolean
//    var fnsLogin: String
//    var fnsPassword: String
//
//    var sharedDataEnabled: Boolean
//
//    var syncEnabled: Boolean
//    var autoSyncEnabled: Boolean
//    val autoSyncWifiOnly: Boolean
//    val syncShowResults:Boolean
//    val syncShowWithResultsOnly:Boolean
}
