package ru.alexeystarchikov.moneywallet.domain

import androidx.datastore.preferences.core.MutablePreferences

interface DashboardTotalsStorage {
    suspend fun reset()
    suspend fun updateIfNeeded(updater: (DashboardTotalsAccessor) -> Unit)
}
