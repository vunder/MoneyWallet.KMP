package ru.alexeystarchikov.moneywallet.main_screen.dashboard.application

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.room3.concurrent.AtomicBoolean
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.serialization.kotlinx.bigdecimal.BigDecimalArraySerializer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsAccessor
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsAccessorFactory
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardTotalsStorage
import ru.alexeystarchikov.moneywallet.dashboard.domain.DashboardValues
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.extensions.zero
import kotlin.time.Clock

class DashboardTotalsStorageImpl(
    dataStoreFactory: DataStoreFactory,
    private val dashboardTotalsAccessorFactory: DashboardTotalsAccessorFactory
) : DashboardTotalsStorage {
    private val _storage = dataStoreFactory.create("dashboard_totals")
    private val _skipUpdate = AtomicBoolean(false)

    override suspend fun reset(skipUpdate: Boolean) {
        if (skipUpdate)
            _skipUpdate.compareAndSet(false, true)
        _storage.edit {
            it.clear()
        }
    }

    override suspend fun update(updater: suspend (DashboardTotalsAccessor) -> Unit) {
        _storage.edit {
            val accessor = dashboardTotalsAccessorFactory.create(it)
            updater(accessor)
            if (accessor.hasChanges)
                it -= DashboardTotalsAccessor.CHANGES_KEY
            accessor.finalizeUpdates()
        }
    }

    override suspend fun updateIfNeeded(updater: (DashboardTotalsAccessor) -> Unit) {
        _storage.edit {
            if (it.contains(DashboardTotalsAccessor.TOTAL_KEY)) {
                val accessor = dashboardTotalsAccessorFactory.create(it)
                updater(accessor)
                it[DashboardTotalsAccessor.CHANGES_KEY] = true
                accessor.finalizeUpdates()
            } else {
                // Forcing changes when dashboard values cleared
                it[longPreferencesKey("foo")] = Clock.System.now().toEpochMilliseconds()
            }
        }
    }

    override val data: Flow<DashboardValues?>
        get() = _storage.data
            .filter {
                if (_skipUpdate.get()) {
                    _skipUpdate.compareAndSet(false, true)
                    false
                } else {
                    true
                }
            }
            .map {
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
            BigDecimal.zero()
        else {
            try {
                Json.decodeFromString(BigDecimalArraySerializer, value)
            } catch (_: Throwable) {
                BigDecimal.zero()
            }
        }
    }
}
