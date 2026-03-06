package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.extensions.zero
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessor
import kotlin.time.Clock

class DashboardTotalsAccessorImpl(
    private val preferences: MutablePreferences
) : DashboardTotalsAccessor {
    private var _changed = false

    override val hasChanges
        get() = _changed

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
            BigDecimal.zero()
        else {
            try {
                Json.decodeFromString(BigDecimalArraySerializer, oldJson)
            } catch (_: Throwable) {
                BigDecimal.zero()
            }
        }
        val newValue = transform(oldValue)
        if (oldValue != newValue) {
            _changed = true
            preferences[key] = Json.encodeToString(BigDecimalArraySerializer, newValue)
        }
    }

    override fun finalizeUpdates() {
        if (_changed) {
            val timestamp = Clock.System.now()
            Log.d(
                "DashboardTotalsAccessorImpl",
                "finalizeUpdates ${timestamp.toLocalDateTime(TimeZone.currentSystemDefault()).date}"
            )
            preferences[DashboardTotalsAccessor.LAST_CHANGED_DATE_KEY] =
                timestamp.toEpochMilliseconds()
        }
    }
}
