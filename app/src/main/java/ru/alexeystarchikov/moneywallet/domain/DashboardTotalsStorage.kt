package ru.alexeystarchikov.moneywallet.domain

import androidx.datastore.preferences.core.MutablePreferences
import java.math.BigDecimal

interface DashboardTotalsStorage {
    fun MutablePreferences.updateDailyIncome(transform: (BigDecimal) -> BigDecimal)
    fun MutablePreferences.updateDailyExpense(transform: (BigDecimal) -> BigDecimal)
    fun MutablePreferences.updateWeeklyIncome(transform: (BigDecimal) -> BigDecimal)
    fun MutablePreferences.updateWeeklyExpense(transform: (BigDecimal) -> BigDecimal)
    fun MutablePreferences.updateMonthlyIncome(transform: (BigDecimal) -> BigDecimal)
    fun MutablePreferences.updateMonthlyExpense(transform: (BigDecimal) -> BigDecimal)
    fun MutablePreferences.updateYearlyIncome(transform: (BigDecimal) -> BigDecimal)
    fun MutablePreferences.updateYearlyExpense(transform: (BigDecimal) -> BigDecimal)
    fun MutablePreferences.updateTotal(transform: (BigDecimal) -> BigDecimal)
    suspend fun reset()
    suspend fun updateIfNeeded(updater: (MutablePreferences) -> Unit)
}
