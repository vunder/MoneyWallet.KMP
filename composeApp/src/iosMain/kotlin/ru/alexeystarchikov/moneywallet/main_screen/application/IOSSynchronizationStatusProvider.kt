package ru.alexeystarchikov.moneywallet.main_screen.application

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncRunStatus

class IOSSynchronizationStatusProvider : SynchronizationStatusProvider {
    override val workName: String = "SynchronizationWorker"
    override val syncInProgress: Flow<Boolean> = flowOf(false)
    override val syncRunStatus: Flow<SyncRunStatus> = flowOf(SyncRunStatus(true, 0, null))
    override val isRunning: Boolean = false

    override fun manualLaunch(authUserId: String, authHeader: String) {
//        TODO("Not yet implemented")
    }

    override fun singleAutoLaunch(wifiOnly: Boolean) {
//        TODO("Not yet implemented")
    }

    override fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean) {
//        TODO("Not yet implemented")
    }

    override fun cancelPeriodical() {
//        TODO("Not yet implemented")
    }
}