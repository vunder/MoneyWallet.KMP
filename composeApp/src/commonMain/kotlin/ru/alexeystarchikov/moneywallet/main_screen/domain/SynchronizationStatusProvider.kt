package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncRunStatus

interface SynchronizationStatusProvider {
    val syncInProgress: Flow<Boolean>
    val syncRunStatus: Flow<SyncRunStatus>

    val isRunning: Boolean
    suspend fun launchOnce(authUserId: String, authHeader: String)
    fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean)
    fun cancelPeriodical()
}