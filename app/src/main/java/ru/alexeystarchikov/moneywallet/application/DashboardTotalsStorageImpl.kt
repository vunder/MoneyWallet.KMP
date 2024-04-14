package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import ru.alexeystarchikov.moneywallet.domain.DashboardTotalsAccessor
import ru.alexeystarchikov.moneywallet.domain.DashboardTotalsStorage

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

    override suspend fun updateIfNeeded(updater: (DashboardTotalsAccessor) -> Unit) {
        storage.edit {
            if (it.contains(DashboardTotalsAccessor.TOTAL_KEY))
                updater(DashboardTotalsAccessorImpl(it))
        }
    }
}
