package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardChartMode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardPeriod
import ru.alexeystarchikov.moneywallet.models.Theme
import kotlin.uuid.Uuid

interface ApplicationPreferenceAccessor : PreferenceBackupRestore {
    val isRussian: Boolean

    suspend fun setTheme(value: Theme)
    val themeFlow: Flow<Theme>
    suspend fun setUseDynamicColor(value: Boolean)
    val useDynamicColorFlow: Flow<Boolean>
    suspend fun setLanguage(value: String?)
    val languageFlow: Flow<String>
    suspend fun setYearlyDashboardValuesMonth(value: Int)
    val yearlyDashboardValuesMonthFlow: Flow<Int>
    suspend fun setDashboardPeriod(value: DashboardPeriod)
    val dashboardPeriodFlow: Flow<DashboardPeriod>

    suspend fun setDashboardChartMode(value: DashboardChartMode)
    val dashboardChartModeFlow: Flow<DashboardChartMode>
    suspend fun setExtendedPreferences(value: Boolean)
    val extendedPreferencesFlow: Flow<Boolean>

    /** Whether a click on a day in the date picker applies it without "OK". */
    val applyDateOnSelectionFlow: Flow<Boolean>
    suspend fun setApplyDateOnSelection(value: Boolean)

    /** Whether wide windows show a list and its details side by side. Device state, not backed up. */
    val listDetailFlow: Flow<Boolean>
    suspend fun setListDetail(value: Boolean)

    suspend fun setTransactionOperations(value: TransactionOperations)
    val transactionOperationsFlow: Flow<TransactionOperations>

    // Runtime
    val version: Flow<String>
    suspend fun setVersion(value: String)

    /** Short version whose What's new the user has seen, or null. Device state, not backed up. */
    val whatsNewSeenVersionFlow: Flow<String?>
    suspend fun setWhatsNewSeenVersion(value: String)
    suspend fun readyToRestore()
    suspend fun isReadyToRestore(): Boolean
    suspend fun restoreDone()

    suspend fun setLastUsedCategoryId(value: Uuid?)
    val lastUsedCategoryIdFlow: Flow<Uuid?>
    suspend fun setLastUsedTransferAccountId(value: Uuid?)
    val lastUsedTransferAccountIdFlow: Flow<Uuid?>
    suspend fun setLastUsedAccountId(value: Uuid?)
    val lastUsedAccountIdFlow: Flow<Uuid?>
    suspend fun setLastUsedProjectId(value: Uuid?)
    val lastUsedProjectIdFlow: Flow<Uuid?>

    suspend fun setAccountsOrder(value: List<Uuid>)
    val accountsOrderFlow: Flow<List<Uuid>>
    suspend fun setBudgetsOrder(value: List<Uuid>)
    val budgetsOrderFlow: Flow<List<Uuid>>
    suspend fun setShowClosedAccounts(value: Boolean)
    val showClosedAccountsFlow: Flow<Boolean>
    suspend fun setShowAccountGroups(value: Boolean)
    val showAccountGroupsFlow: Flow<Boolean>

    suspend fun setShowQrScanIcon(value: Boolean)
    val showQrScanIconFlow: Flow<Boolean>
}
