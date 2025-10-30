package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ionspin.kotlin.bignum.decimal.BigDecimal

interface DashboardTotalsAccessor {
    val hasChanges: Boolean
    val lastUpdateDate: Long
    fun updateDailyIncome(transform: (BigDecimal) -> BigDecimal)
    fun updateDailyExpense(transform: (BigDecimal) -> BigDecimal)
    fun updateWeeklyIncome(transform: (BigDecimal) -> BigDecimal)
    fun updateWeeklyExpense(transform: (BigDecimal) -> BigDecimal)
    fun updateMonthlyIncome(transform: (BigDecimal) -> BigDecimal)
    fun updateMonthlyExpense(transform: (BigDecimal) -> BigDecimal)
    fun updateYearlyIncome(transform: (BigDecimal) -> BigDecimal)
    fun updateYearlyExpense(transform: (BigDecimal) -> BigDecimal)
    fun updateTotal(transform: (BigDecimal) -> BigDecimal)

    /**
     * Called after all possible changes have been made
     * Setting date when changes were made
     */
    fun finalizeUpdates()

    companion object {
        val DAILY_INCOME_KEY = stringPreferencesKey("daily_income")
        val DAILY_EXPENSE_KEY = stringPreferencesKey("daily_expense")
        val WEEKLY_INCOME_KEY = stringPreferencesKey("weekly_income")
        val WEEKLY_EXPENSE_KEY = stringPreferencesKey("weekly_expense")
        val MONTHLY_INCOME_KEY = stringPreferencesKey("monthly_income")
        val MONTHLY_EXPENSE_KEY = stringPreferencesKey("monthly_expense")
        val YEARLY_INCOME_KEY = stringPreferencesKey("yearly_income")
        val YEARLY_EXPENSE_KEY = stringPreferencesKey("yearly_expense")
        val TOTAL_KEY = stringPreferencesKey("total")
        val CHANGES_KEY = booleanPreferencesKey("changes")
        val LAST_CHANGED_DATE_KEY = longPreferencesKey("last_changed_date")
    }
}
