package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessor
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValues
import java.math.BigDecimal

class DashboardTotalsStorageImpl(
    context: Context
) : DashboardTotalsStorage {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dashboard_totals")
    private val storage = context.dataStore

    override suspend fun reset() {
        storage.edit {
            it.clear()
        }
    }

    override suspend fun update(updater: (DashboardTotalsAccessor) -> Unit) {
        storage.edit {
            updater(DashboardTotalsAccessorImpl(it))
        }
    }

    override suspend fun updateIfNeeded(updater: (DashboardTotalsAccessor) -> Unit) {
        storage.edit {
            if (it.contains(DashboardTotalsAccessor.TOTAL_KEY))
                updater(DashboardTotalsAccessorImpl(it))
        }
    }

    override val data: Flow<DashboardValues?>
        get() = storage.data.map {
            if (!it.contains(DashboardTotalsAccessor.TOTAL_KEY))
                null
            else
                DashboardValues(
                    it.valueOrZero(DashboardTotalsAccessor.DAILY_INCOME_KEY),
                    it.valueOrZero(DashboardTotalsAccessor.DAILY_EXPENSE_KEY),
                    it.valueOrZero(DashboardTotalsAccessor.WEEKLY_INCOME_KEY),
                    it.valueOrZero(DashboardTotalsAccessor.WEEKLY_EXPENSE_KEY),
                    it.valueOrZero(DashboardTotalsAccessor.MONTHLY_INCOME_KEY),
                    it.valueOrZero(DashboardTotalsAccessor.MONTHLY_EXPENSE_KEY),
                    it.valueOrZero(DashboardTotalsAccessor.YEARLY_INCOME_KEY),
                    it.valueOrZero(DashboardTotalsAccessor.YEARLY_EXPENSE_KEY),
                    it.valueOrZero(DashboardTotalsAccessor.TOTAL_KEY)
                )
        }

    private fun Preferences.valueOrZero(key: Preferences.Key<String>): BigDecimal {
        val value = this[key]
        return if (value.isNullOrBlank())
            BigDecimal.ZERO
        else
            Json.decodeFromString(BigDecimalSerializer, value)
    }
}
