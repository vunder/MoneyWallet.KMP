package ru.alexeystarchikov.moneywallet.main_screen.application

import android.content.Context
import androidx.work.WorkInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.SignInHandlerActivity
import ru.alexeystarchikov.moneywallet.domain.NotificationSyncConflictResolution
import ru.alexeystarchikov.moneywallet.main_screen.domain.SynchronizationStatusProvider
import ru.alexeystarchikov.moneywallet.preferences.synchronization.domain.SyncRunStatus
import ru.alexeystarchikov.moneywallet.synchronization.RunningSyncs
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import java.util.concurrent.ExecutionException
import kotlin.math.max

class AndroidSynchronizationStatusProvider(
    private val context: Context
) : SynchronizationStatusProvider {
    override val workName: String = SynchronizationWorker::class.qualifiedName ?: ""

    override val syncInProgress: Flow<Boolean> =
        SynchronizationWorker.getWorkInfosFlow(context)
            .map { it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING } }

    override val syncRunStatus: Flow<SyncRunStatus> =
        SynchronizationWorker.getWorkInfosFlow(context)
            .map {
                val runInfo = it.maxByOrNull { workInfo ->
                    max(
                        workInfo.progress.getLong("LAST_EXECUTED_TIME", 0),
                        workInfo.outputData.getLong("LAST_EXECUTED_TIME", 0)
                    )
                }
                return@map runInfo
            }
            .map { runInfo ->
                val progress =
                    runInfo?.progress?.getInt(SynchronizationWorker.PROGRESS_VALUE, -1) ?: -1
                val progressMessage =
                    runInfo?.progress?.getString(SynchronizationWorker.PROGRESS_MESSAGE)
                return@map SyncRunStatus(
                    finished = runInfo?.state?.isFinished == true,
                    progress = progress,
                    progressMessage = progressMessage
                )
            }

    override val isRunning: Boolean
        get() {
            val info = SynchronizationWorker.getWorkInfos(context)
            return info.any { it.state == WorkInfo.State.RUNNING }
        }

    override val autoSyncTimeout: Int = 10

    override fun manualLaunch(authUserId: String, authHeader: String) {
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

    override fun singleAutoLaunch(
        wifiOnly: Boolean,
        authUserId: String,
        authHeader: String,
        tags: String
    ) =
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SynchronizationWorker.launchOnce(
                    context,
                    userId = authUserId,
                    authHeader = authHeader,
                    forceHideNotification = true,
                    autoLaunch = true,
                    wifiOnly = wifiOnly,
                    tags = tags
                )
            } catch (ignored: ExecutionException) {
            }
        }

    override fun runPeriodically(hoursPeriod: Double, wifiOnly: Boolean) =
        SynchronizationWorker.launchPeriodically(
            context,
            hoursPeriod,
            wifiOnly
        )

    override fun cancelPeriodical() {
        SynchronizationWorker.cancelPeriodically(context)
    }

    override suspend fun stopRunning() = RunningSyncs.shared.stop()

    override fun syncWithOptions(options: NotificationSyncConflictResolution) =
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SynchronizationWorker.launchOnce(
                    context,
                    userId = options.userId,
                    authHeader = options.authHeader,
                    hideEmptyNotification = options.hideEmptyNotifications,
                    forceHideNotification = options.forceHideNotifications,
                    scheduleSyncState = when (options) {
                        is NotificationSyncConflictResolution.NormalSync -> SignInHandlerActivity.SYNC_NORMAL
                        is NotificationSyncConflictResolution.ReplaceData -> SignInHandlerActivity.SYNC_REPLACE_DATA_FROM_SERVER
                        else -> return@launch
                    },
                    forceJobType = options.jobType,
                    wifiOnly = options.wifiOnly
                )
            } catch (ignored: ExecutionException) {
            }
        }
}
