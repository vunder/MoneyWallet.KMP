package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import kotlinx.coroutines.flow.Flow

interface DashboardTotalsStorage {
    suspend fun reset()
    suspend fun update(updater: suspend (DashboardTotalsAccessor) -> Unit)
    suspend fun updateIfNeeded(updater: (DashboardTotalsAccessor) -> Unit)

    val data: Flow<DashboardValues?>
}
