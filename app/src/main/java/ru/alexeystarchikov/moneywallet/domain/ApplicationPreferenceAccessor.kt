package ru.alexeystarchikov.moneywallet.domain

import com.benasher44.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Theme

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
    var lastUsedCategoryId: Uuid
    fun resetLastUsedCategory()
    var lastUsedTransferAccountId: Uuid
    fun resetLastUsedTransferAccount()
    var lastUsedAccountId: Uuid
    fun resetLastUsedAccount()
    var lastUsedProjectId: Uuid
    var accountsOrder: List<Uuid>
    val accountsOrderFlow: Flow<List<Uuid>>
    var budgetsOrder: List<Uuid>
    val budgetsOrderFlow: Flow<List<Uuid>>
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
