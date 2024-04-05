package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.models.Theme
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncPeriod
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthProvider
import java.util.UUID

interface ApplicationPreferenceAccessor {
    val isRussian: Boolean

    var theme: Theme
    val themeFlow: Flow<Theme>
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

    fun resetDashboard()
}
