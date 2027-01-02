package ru.alexeystarchikov.moneywallet.main_screen.domain

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.domain.NotificationSyncConflictResolution
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncRunStatus

interface SynchronizationStatusProvider {
    val workName: String
    val syncInProgress: Flow<Boolean>
    val syncRunStatus: Flow<SyncRunStatus>

    val isRunning: Boolean

    val autoSyncTimeout: Int

    /**
     * User manually press "sync" button
     */
    fun manualLaunch(authUserId: String, authHeader: String)

    /**
     * Run sync when autosync is on and there were changes
     * Do not keep sync notification
     */
    fun singleAutoLaunch(
        wifiOnly: Boolean,
        authUserId: String = "",
        authHeader: String = "",
        tags: String = ""
    ): Job
    fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean)
    fun cancelPeriodical()

    /** Cancels the running sync and waits for its end. Throws if it does not end in time. */
    suspend fun stopRunning()

    fun syncWithOptions(options: NotificationSyncConflictResolution): Job
}
