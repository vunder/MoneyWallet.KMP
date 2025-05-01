package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncRunStatus

class JVMSynchronizationStatusProvider : SynchronizationStatusProvider {
    override val syncInProgress: Flow<Boolean> = flowOf(false)
    override val syncRunStatus: Flow<SyncRunStatus> = flowOf(SyncRunStatus(true, 0, null))
    override val isRunning: Boolean = false

    override fun launchOnce(authUserId: String, authHeader: String) {
        GlobalBus.post(ShowSnackbarMessageEvent("Synchronization is not available yet on desktop"))
    }

    override fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean) {
        GlobalBus.post(ShowSnackbarMessageEvent("Periodical synchronization is not available yet on desktop"))
    }

    override fun cancelPeriodical() {
    }
}