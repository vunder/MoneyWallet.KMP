package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessor
import java.math.BigDecimal
import java.util.Date

class DashboardTotalsAccessorImpl(
    private val preferences: MutablePreferences
) : DashboardTotalsAccessor {
    private var _changed = false
    val hasChanges get() = _changed

    override var lastUpdateDate: Long
        get() = preferences[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] ?: 0
        set(value) {
            preferences[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = value
        }

    override fun updateDailyIncome(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(preferences, DashboardTotalsAccessor.DAILY_INCOME_KEY, transform)

    override fun updateDailyExpense(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(preferences, DashboardTotalsAccessor.DAILY_EXPENSE_KEY, transform)

    override fun updateWeeklyIncome(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(preferences, DashboardTotalsAccessor.WEEKLY_INCOME_KEY, transform)

    override fun updateWeeklyExpense(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(preferences, DashboardTotalsAccessor.WEEKLY_EXPENSE_KEY, transform)

    override fun updateMonthlyIncome(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(preferences, DashboardTotalsAccessor.MONTHLY_INCOME_KEY, transform)

    override fun updateMonthlyExpense(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(
            preferences,
            DashboardTotalsAccessor.MONTHLY_EXPENSE_KEY,
            transform
        )

    override fun updateYearlyIncome(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(preferences, DashboardTotalsAccessor.YEARLY_INCOME_KEY, transform)

    override fun updateYearlyExpense(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(preferences, DashboardTotalsAccessor.YEARLY_EXPENSE_KEY, transform)

    override fun updateTotal(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(preferences, DashboardTotalsAccessor.TOTAL_KEY, transform)

    private fun updateWithTransformation(
        preferences: MutablePreferences,
        key: Preferences.Key<String>,
        transform: (BigDecimal) -> BigDecimal
    ) {
        val json = preferences[key]
        val value = if (json.isNullOrEmpty())
            BigDecimal.ZERO
        else
            Json.decodeFromString(BigDecimalSerializer, json)
        val newValue = transform(value)
        if (value != newValue)
            _changed = true
        preferences[key] = Json.encodeToString(BigDecimalSerializer, newValue)
        preferences[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = Date().time
    }
}
