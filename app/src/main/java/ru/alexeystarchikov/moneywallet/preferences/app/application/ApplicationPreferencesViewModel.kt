package ru.alexeystarchikov.moneywallet.preferences.app.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.models.Theme

class ApplicationPreferencesViewModel(
    private val preferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val theme = preferenceAccessor.themeFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, Theme.System)

    fun setTheme(value: Theme) = runBlocking {
        preferenceAccessor.setTheme(value)
    }

    val useDynamicColor = preferenceAccessor.useDynamicColorFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, true)

    fun setUseDynamicColor(value: Boolean) = runBlocking{
        preferenceAccessor.setUseDynamicColor(value)
    }

    val language = preferenceAccessor.languageFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, "System")

    fun setLanguage(value: String) = runBlocking {
        preferenceAccessor.setLanguage(value)
    }

    val yearlyValues = preferenceAccessor.yearlyDashboardValuesFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val yearlyValuesMonth = preferenceAccessor.yearlyDashboardValuesMonthFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    fun setYearlyValues(value: Boolean) = runBlocking {
        preferenceAccessor.setYearlyDashboardValues(value)
    }

    val transactionOperations = preferenceAccessor.transactionOperationsFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, TransactionOperations.DefaultSet)

    fun setTransactionOperations(value: TransactionOperations) = runBlocking {
        preferenceAccessor.setTransactionOperations(value)
    }

    fun setYearlyValuesMonth(value: Int) = runBlocking {
        preferenceAccessor.setYearlyDashboardValuesMonth(value)
    }

    val extendedPreferences = preferenceAccessor.extendedPreferencesFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    fun setExtendedPreferences(value: Boolean) = runBlocking {
        preferenceAccessor.setExtendedPreferences(value)
    }
}
