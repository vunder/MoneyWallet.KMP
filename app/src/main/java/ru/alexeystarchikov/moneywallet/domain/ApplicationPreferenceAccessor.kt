package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Theme
import java.util.UUID

interface ApplicationPreferenceAccessor {
    val isRussian: Boolean

    var theme: Theme
    val themeFlow: Flow<Theme>
    var useDynamicColor: Boolean
    val useDynamicColorFlow: Flow<Boolean>
    var language: String
    val languageFlow: Flow<String>
    var yearlyDashboardValues: Boolean
    val yearlyDashboardValuesFlow: Flow<Boolean>
    var yearlyDashboardValuesMonth: Int
    val yearlyDashboardValuesMonthFlow: Flow<Int>
    var extendedPreferences: Boolean
    val extendedPreferencesFlow: Flow<Boolean>
    var transactionOperations: TransactionOperations
    val transactionOperationsFlow: Flow<TransactionOperations>

    // Runtime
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
    val budgetsOrderFlow: Flow<List<UUID>>
    var showClosedAccounts: Boolean
    val showClosedAccountsFlow: Flow<Boolean>
    var showAccountGroups: Boolean
    val showAccountGroupsFlow: Flow<Boolean>
    // Runtime - Transactions
    var preserveDecimals: Boolean
    val preserveDecimalsFlow: Flow<Boolean>
    var showQrScanIcon: Boolean
    val showQrScanIconFlow: Flow<Boolean>
}
