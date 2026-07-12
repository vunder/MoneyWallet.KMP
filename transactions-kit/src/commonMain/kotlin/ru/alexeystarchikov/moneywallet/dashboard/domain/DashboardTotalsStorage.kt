package ru.alexeystarchikov.moneywallet.dashboard.domain

import kotlinx.coroutines.flow.Flow

interface DashboardTotalsStorage {
    suspend fun reset(skipUpdate: Boolean = false)
    suspend fun update(updater: suspend (DashboardTotalsAccessor) -> Unit)
    suspend fun updateIfNeeded(updater: (DashboardTotalsAccessor) -> Unit)

    val data: Flow<DashboardValues?>
}
