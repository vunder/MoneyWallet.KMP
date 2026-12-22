package ru.alexeystarchikov.moneywallet.preferences.app.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.ListDetailExperimentAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.getCurrentStore
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification

class ApplicationPreferencesViewModel(
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val database: IMoneyWalletDatabase,
    private val platform: Platform,
    private val appService: AppServices,
    private val listDetailExperiment: ListDetailExperimentAccessor
) : ViewModel() {
    val listDetail = listDetailExperiment.enabledFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setListDetail(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        listDetailExperiment.setEnabled(value)
    }

    val theme = preferenceAccessor.themeFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, Theme.System)

    fun setTheme(value: Theme) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setTheme(value)
    }

    val hasDynamicColorsSupport
        get() = appService.hasDynamicColors

    val useDynamicColor = preferenceAccessor.useDynamicColorFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setUseDynamicColor(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setUseDynamicColor(value)
    }

    val language = preferenceAccessor.languageFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, "System")

    fun setLanguage(value: String) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setLanguage(value)
        appService.restartApp()
    }

    val yearlyValuesMonth = preferenceAccessor.yearlyDashboardValuesMonthFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val transactionOperations = preferenceAccessor.transactionOperationsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, TransactionOperations.DefaultSet)

    fun setTransactionOperations(value: TransactionOperations) =
        viewModelScope.launch(Dispatchers.IO) {
            preferenceAccessor.setTransactionOperations(value)
        }

    fun setYearlyValuesMonth(value: Int) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setYearlyDashboardValuesMonth(value)
    }

    val extendedPreferences = preferenceAccessor.extendedPreferencesFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setExtendedPreferences(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setExtendedPreferences(value)
    }

    val applyDateOnSelection = preferenceAccessor.applyDateOnSelectionFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, platform.isDesktop)

    fun setApplyDateOnSelection(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setApplyDateOnSelection(value)
    }

    fun resetDashboard() = CoroutineScope(Dispatchers.IO).launch {
        dashboardStorage.reset()
        database.budgetDao.resetBudgetsBalance()
    }

    fun resetAccountsBalance() = CoroutineScope(Dispatchers.IO).launch {
        database.accountDao.updateAccountsBalance()
        GlobalBus.post(DataChangeNotification("Account", Account()))
    }

    fun sendEmailWithLogs() {
        val subject = "#MoneyWallet ${BuildKonfig.VERSION_NAME} log info"
        val body = buildString(500) {
            append("App=").appendLine(BuildKonfig.VERSION_NAME)
            append("Android=").appendLine(platform.name)
            if (platform.deviceName.isNotBlank())
                append("Device=").appendLine(platform.deviceName)
            append("Platform=").appendLine(platform.platform)
            append("Flavor=").appendLine(getCurrentStore())
            append("DB_VERSION=").appendLine(DB_VERSION)

            appendLine()

            appendLine(appService.getApplicationLogs())
        }
        appService.launchEmail("support@money-wallet.net", subject, body)
    }
}
