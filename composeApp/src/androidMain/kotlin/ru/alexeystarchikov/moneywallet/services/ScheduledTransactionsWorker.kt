package ru.alexeystarchikov.moneywallet.services

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.domain.SynchronizationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker.Companion.FORCE_HIDE_NOTIFICATION
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker.Companion.HIDE_EMPTY_NOTIFICATION
import ru.alexeystarchikov.moneywallet.synchronization.SynchronizationWorker.Companion.JOB_TYPE
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlin.uuid.Uuid

class ScheduledTransactionsWorker(
    context: Context,
    workerParams: WorkerParameters,
    wdb: IWorkDatabase,
    private val scheduledTransactionProcessor: ScheduledTransactionProcessor,
    private val syncPreferenceAccessor: SynchronizationPreferenceAccessor,
    crashLogger: CrashLogger
) : BasicCoroutineWorker(context, workerParams, wdb, crashLogger) {
    override suspend fun canDoWork(lastWork: Work?): Boolean {
        val hour = currentLocalDateTime().hour
        val forceExecution = inputData.getBoolean(FORCE_EXECUTION, false)
        return hour in 8..21 || forceExecution
    }

    override fun getLaunchType(): LaunchType = LaunchType.Periodical

    override suspend fun processWork(wdb: IWorkDatabase, work: Work): Result {
        setProgress(resultData)
        val lastRun = wdb.workDao.getLastRun(this::class.simpleName ?: "")
        val forceExecution = inputData.getBoolean(FORCE_EXECUTION, false)
        if (syncPreferenceAccessor.autoSyncEnabledFlow.first() && !forceExecution) {
            wdb.worklogDao.removeChildren(work.id)
            wdb.workDao.remove(work)
            runOnceWithSyncWrapper(
                applicationContext,
                syncPreferenceAccessor.autoSyncWifiOnlyFlow.first(),
                inputData,
                tags
            )
            return Result.success(resultData)
        }
        val notificationShowed = scheduledTransactionProcessor.process(lastRun)
        if (notificationShowed)
            wdb.worklogDao.add(
                Worklog(
                    id = Uuid.new(),
                    parentId = work.id,
                    name = "notifiedLast",
                    value = lastRun.toString()
                )
            )
        finishWithSuccess(wdb, work, "schedule", notificationShowed.toString())
        return Result.success(resultData)
    }

    companion object {
        private const val JOB_UNIQUE_NAME = "ScheduledTransactions"
        private const val JOB_TAG = "ScheduledTransactions_NotificationsTag"
        private const val FORCE_EXECUTION = "FORCE_EXECUTION"

        fun runPeriodically(context: Context) {
            var policy = ExistingPeriodicWorkPolicy.KEEP
            try {
                val info = WorkManager.getInstance(context)
                    .getWorkInfosForUniqueWork(JOB_UNIQUE_NAME).get()
                if (info.any { it.tags.contains(JOB_TAG) }) {
                    //Works with tag will use KEEP strategy
                    if (info.isEmpty() || info.last().state.isFinished) {
                        policy = ExistingPeriodicWorkPolicy.KEEP
                    } else if (info[0].state == WorkInfo.State.ENQUEUED) {
                        return
                    }
                } else {
                    policy = ExistingPeriodicWorkPolicy.UPDATE
                }
            } catch (_: ExecutionException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            } catch (_: InterruptedException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            }
            val now = Calendar.getInstance(Locale.getDefault())
            val dueDate = Calendar.getInstance(Locale.getDefault()).apply {
                this[Calendar.MINUTE] = 0
                this[Calendar.SECOND] = 0
                this[Calendar.MILLISECOND] = 0
                this.add(Calendar.HOUR, 1)
            }
            val scheduleRequest =
                PeriodicWorkRequestBuilder<ScheduledTransactionsWorker>(1, TimeUnit.HOURS)
                    .setInitialDelay(dueDate.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS)
                    .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                        TimeUnit.MILLISECONDS
                    )
                    .addTag(JOB_TAG)
                    .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                JOB_UNIQUE_NAME,
                policy,
                scheduleRequest
            )
        }

        fun runOnceWithSyncWrapper(
            context: Context,
            wifiOnly: Boolean,
            input: Data,
            tags: Set<String>
        ) {
            val initialSyncRequest = createSyncRequest(wifiOnly)
            val scheduleProcessingRequest =
                OneTimeWorkRequest.Builder(ScheduledTransactionsWorker::class.java)
                    .setInputData(
                        Data.Builder()
                            .putAll(input)
                            .putBoolean(FORCE_EXECUTION, true)
                            .build()
                    )
                    .apply {
                        tags.forEach { addTag(it) }
                    }
                    .build()
            val finalSyncRequestRequest = createSyncRequest(wifiOnly)
            WorkManager.getInstance(context)
                .beginWith(initialSyncRequest)
                .then(scheduleProcessingRequest)
                .then(finalSyncRequestRequest)
                .enqueue()
        }

        private fun createSyncRequest(wifiOnly: Boolean): OneTimeWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequest.Builder(SynchronizationWorker::class.java)
                .setConstraints(constraints)
                .setInputData(
                    Data.Builder()
                        .putBoolean(HIDE_EMPTY_NOTIFICATION, true)
                        .putBoolean(FORCE_HIDE_NOTIFICATION, true)
                        .putString(JOB_TYPE, "auto")
                        .build()
                )
                .build()
            return request
        }

//        fun cancelPeriodically(context: Context) =
//            WorkManager.getInstance(context).cancelUniqueWork(JOB_UNIQUE_NAME)
    }
}
