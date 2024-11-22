package ru.alexeystarchikov.moneywallet.domain

import com.benasher44.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Theme

interface ApplicationPreferenceAccessor : PreferenceBackupRestore {
    val isRussian: Boolean

    suspend fun setTheme(value: Theme)
    val themeFlow: Flow<Theme>
    suspend fun setUseDynamicColor(value: Boolean)
    val useDynamicColorFlow: Flow<Boolean>
    suspend fun setLanguage(value: String)
    val languageFlow: Flow<String>
    suspend fun setYearlyDashboardValues(value: Boolean)
    val yearlyDashboardValuesFlow: Flow<Boolean>
    suspend fun setYearlyDashboardValuesMonth(value: Int)
    val yearlyDashboardValuesMonthFlow: Flow<Int>
    suspend fun setExtendedPreferences(value: Boolean)
    val extendedPreferencesFlow: Flow<Boolean>
    suspend fun setTransactionOperations(value: TransactionOperations)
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
