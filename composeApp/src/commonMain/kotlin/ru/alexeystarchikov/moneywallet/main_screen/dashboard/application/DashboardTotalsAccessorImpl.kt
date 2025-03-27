package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.datetime.Clock
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessor

class DashboardTotalsAccessorImpl(
    private val preferences: MutablePreferences
) : DashboardTotalsAccessor {
    private var _changed = false
    val hasChanges get() = _changed

    override val lastUpdateDate: Long
        get() = preferences[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] ?: 0
//        set(value) {
//            preferences[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] = value
//        }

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
        val oldJson = preferences[key]
        val oldValue = if (oldJson.isNullOrEmpty())
            BigDecimal.ZERO
        else {
            try {
                Json.decodeFromString(BigDecimalArraySerializer, oldJson)
            } catch (ignore: Throwable) {
                BigDecimal.ZERO
            }
        }
        val newValue = transform(oldValue)
        if (oldValue != newValue) {
            _changed = true
            preferences[key] = Json.encodeToString(BigDecimalArraySerializer, newValue)
            preferences[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] =
                Clock.System.now().toEpochMilliseconds()
        }
    }
}
