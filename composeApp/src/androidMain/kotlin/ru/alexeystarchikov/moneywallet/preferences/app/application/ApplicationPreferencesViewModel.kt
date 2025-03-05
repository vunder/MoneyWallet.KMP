@file:OptIn(ExperimentalUuidApi::class)

package ru.alexeystarchikov.moneywallet.preferences.app.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import kotlin.uuid.ExperimentalUuidApi

class ApplicationPreferencesViewModel(
    private val preferenceAccessor: ApplicationPreferenceAccessor,
    private val dashboardStorage: DashboardTotalsStorage,
    private val database: MoneyWalletDatabase
) : ViewModel() {
    val theme = preferenceAccessor.themeFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, Theme.System)

    fun setTheme(value: Theme) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setTheme(value)
    }

    val useDynamicColor = preferenceAccessor.useDynamicColorFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setUseDynamicColor(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setUseDynamicColor(value)
    }

    val language = preferenceAccessor.languageFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, "System")

    fun setLanguage(value: String) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setLanguage(value)
    }

    val yearlyValues = preferenceAccessor.yearlyDashboardValuesFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val yearlyValuesMonth = preferenceAccessor.yearlyDashboardValuesMonthFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    fun setYearlyValues(value: Boolean) = viewModelScope.launch(Dispatchers.IO) {
        preferenceAccessor.setYearlyDashboardValues(value)
    }

    val transactionOperations = preferenceAccessor.transactionOperationsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, TransactionOperations.DefaultSet)

    fun setTransactionOperations(value: TransactionOperations) = viewModelScope.launch(Dispatchers.IO) {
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

    fun resetDashboard() = CoroutineScope(Dispatchers.IO).launch {
        dashboardStorage.reset()
        database.openHelper.writableDatabase.execSQL("UPDATE Budget SET Balance=null, BalanceLastUpdate = null")
    }

    fun resetAccountsBalance() {
        database.openHelper.writableDatabase.execSQL("UPDATE Account SET Balance=(SELECT TOTAL(Amount) FROM `Transaction` WHERE AccountAccountID=AccountID)")
        GlobalBus.post(DataChangeNotification("Account", Account()))
    }
}
