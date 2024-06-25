package ru.alexeystarchikov.moneywallet.preferences.app.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionOperations
import ru.alexeystarchikov.moneywallet.models.Theme
import javax.inject.Inject

@HiltViewModel
class ApplicationPreferencesViewModel @Inject constructor(
    private val preferenceAccessor: ApplicationPreferenceAccessor
) : ViewModel() {
    val theme = preferenceAccessor.themeFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.theme)

    fun setTheme(value: Theme) {
        preferenceAccessor.theme = value
    }

    val useDynamicColor = preferenceAccessor.useDynamicColorFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.useDynamicColor)

    fun setUseDynamicColor(value: Boolean) {
        preferenceAccessor.useDynamicColor = value
    }

    val language = preferenceAccessor.languageFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, preferenceAccessor.language)

    fun setLanguage(value: String) {
        preferenceAccessor.language = value
    }

    val yearlyValues
        get() = preferenceAccessor.yearlyDashboardValuesFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.yearlyDashboardValues
            )

    val yearlyValuesMonth
        get() = preferenceAccessor.yearlyDashboardValuesMonthFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.yearlyDashboardValuesMonth
            )

    fun setYearlyValues(value: Boolean) {
        preferenceAccessor.yearlyDashboardValues = value
    }

    val transactionOperations
        get() = preferenceAccessor.transactionOperationsFlow
            .stateIn(
                viewModelScope,
                SharingStarted.Lazily,
                preferenceAccessor.transactionOperations
            )

    fun setTransactionOperations(value: TransactionOperations) {
        preferenceAccessor.transactionOperations = value
    }

    fun setYearlyValuesMonth(value: Int) {
        preferenceAccessor.yearlyDashboardValuesMonth = value
    }

    val extendedPreferences
        get() = preferenceAccessor.extendedPreferencesFlow.stateIn(
            viewModelScope,
            SharingStarted.Lazily,
            preferenceAccessor.extendedPreferences
        )

    fun setExtendedPreferences(value: Boolean) {
        preferenceAccessor.extendedPreferences = value
    }
}
