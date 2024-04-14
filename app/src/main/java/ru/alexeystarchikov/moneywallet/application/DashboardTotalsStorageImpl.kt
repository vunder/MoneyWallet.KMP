package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.domain.DashboardTotalsStorage
import java.math.BigDecimal

class DashboardTotalsStorageImpl(
    context: Context
) : DashboardTotalsStorage {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dashboard_totals")
    private val storage = context.dataStore

    suspend fun foo() {
        storage.edit { }
    }

    override fun MutablePreferences.updateDailyIncome(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(this, DAILY_INCOME_KEY, transform)

    override fun MutablePreferences.updateDailyExpense(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(this, DAILY_EXPENSE_KEY, transform)

    override fun MutablePreferences.updateWeeklyIncome(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(this, WEEKLY_INCOME_KEY, transform)

    override fun MutablePreferences.updateWeeklyExpense(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(this, WEEKLY_EXPENSE_KEY, transform)

    override fun MutablePreferences.updateMonthlyIncome(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(this, MONTHLY_INCOME_KEY, transform)

    override fun MutablePreferences.updateMonthlyExpense(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(this, MONTHLY_EXPENSE_KEY, transform)

    override fun MutablePreferences.updateYearlyIncome(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(this, YEARLY_INCOME_KEY, transform)

    override fun MutablePreferences.updateYearlyExpense(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(this, YEARLY_EXPENSE_KEY, transform)

    override fun MutablePreferences.updateTotal(transform: (BigDecimal) -> BigDecimal) =
        updateWithTransformation(this, TOTAL_KEY, transform)

    override suspend fun reset() {
        storage.edit {
            it.clear()
        }
    }

    override suspend fun updateIfNeeded(updater: (MutablePreferences) -> Unit) {
        storage.edit {
            if (it.contains(TOTAL_KEY))
                updater(it)
        }
    }

    private fun updateWithTransformation(
        preferences: MutablePreferences,
        key: Preferences.Key<String>,
        transform: (BigDecimal) -> BigDecimal
    ) {
        val json = preferences[key]
        val value = if (json.isNullOrEmpty())
            BigDecimal.ZERO
        else
            Json.decodeFromString(json)
        val newValue = transform(value)
        preferences[key] = Json.encodeToString(newValue)
    }

    companion object {
        private val DAILY_INCOME_KEY = stringPreferencesKey("daily_income")
        private val DAILY_EXPENSE_KEY = stringPreferencesKey("daily_expense")
        private val WEEKLY_INCOME_KEY = stringPreferencesKey("weekly_income")
        private val WEEKLY_EXPENSE_KEY = stringPreferencesKey("weekly_expense")
        private val MONTHLY_INCOME_KEY = stringPreferencesKey("monthly_income")
        private val MONTHLY_EXPENSE_KEY = stringPreferencesKey("monthly_expense")
        private val YEARLY_INCOME_KEY = stringPreferencesKey("yearly_income")
        private val YEARLY_EXPENSE_KEY = stringPreferencesKey("yearly_expense")
        private val TOTAL_KEY = stringPreferencesKey("total")
    }

}
