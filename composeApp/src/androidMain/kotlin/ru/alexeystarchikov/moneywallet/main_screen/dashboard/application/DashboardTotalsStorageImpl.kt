package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.helpers.BigDecimalSerializer
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsAccessor
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.DashboardValues
import java.math.BigDecimal

class DashboardTotalsStorageImpl(
    context: Context
) : DashboardTotalsStorage {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dashboard_totals")
    private val _storage = context.dataStore

    override suspend fun reset() {
        _storage.edit {
            it.clear()
        }
    }

    override suspend fun update(updater: suspend (DashboardTotalsAccessor) -> Unit) {
        _storage.edit {
            val accessor = DashboardTotalsAccessorImpl(it)
            updater(accessor)
            if (accessor.hasChanges)
                it -= DashboardTotalsAccessor.CHANGES_KEY
        }
    }

    override suspend fun updateIfNeeded(updater: (DashboardTotalsAccessor) -> Unit) {
        _storage.edit {
            if (it.contains(DashboardTotalsAccessor.TOTAL_KEY)) {
                updater(DashboardTotalsAccessorImpl(it))
                it[DashboardTotalsAccessor.CHANGES_KEY] = true
            }
        }
    }

    override val data: Flow<DashboardValues?>
        get() = _storage.data.map {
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
                    it.valueOrZero(DashboardTotalsAccessor.TOTAL_KEY),
                    isNew = !it.contains(DashboardTotalsAccessor.CHANGES_KEY)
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
