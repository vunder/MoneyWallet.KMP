package ru.alexeystarchikov.moneywallet.main_screen.application

import android.content.Context
import androidx.work.WorkInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import java.util.concurrent.ExecutionException

class AndroidSynchronizationStatusProvider(
    private val context: Context
) : SynchronizationStatusProvider {
    override val syncInProgress: Flow<Boolean> =
        SynchronizationWorker.getWorkInfosFlow(context)
            .map { it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING } }

    override val isRunning: Boolean
        get() {
            val info = SynchronizationWorker.getWorkInfos(context)
            return info.any { it.state == WorkInfo.State.RUNNING }
        }

    override fun launchOnce(authUserId: String, authHeader: String) =
        try {
            SynchronizationWorker.launchOnce(
                context,
                userId = authUserId,
                authHeader = authHeader,
                wifiOnly = false
            )
        } catch (ignored: ExecutionException) {
        }
}