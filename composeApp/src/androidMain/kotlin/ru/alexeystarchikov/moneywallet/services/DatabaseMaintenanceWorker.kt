package ru.alexeystarchikov.moneywallet.services

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.helpers.currentLocalDateTime
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Work
import ru.alexeystarchikov.moneywallet.models.worklog.Worklog
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import kotlin.uuid.Uuid

class DatabaseMaintenanceWorker(
    context: Context,
    workerParams: WorkerParameters,
    wdb: IWorkDatabase,
    private val processor: DatabaseMaintenanceProcessor,
    crashLogger: CrashLogger
) : BasicCoroutineWorker(context, workerParams, wdb, crashLogger) {
    override fun getLaunchType(): LaunchType {
        return if (inputData.getBoolean(
                IS_MANUAL_LAUNCH,
                false
            )
        ) LaunchType.Manual else LaunchType.Periodical
    }

    override suspend fun processWork(wdb: IWorkDatabase, work: Work): Result {
        var hasError = false

        val integrityCheckError = processor.integrityCheck {
            wdb.worklogDao.add(
                Worklog(
                    id = Uuid.new(),
                    parentId = work.id,
                    name = "db-maintenance.integrity.check-result",
                    value = it
                )
            )
        }
        if (integrityCheckError.isNotBlank()) {
            hasError = true
            finishWithError(
                wdb,
                work,
                "db-maintenance.integrity",
                "Integrity check: $integrityCheckError"
            )
        }

        hasError = processor.databaseCheck { e ->
            finishWithError(
                wdb,
                work,
                "db-maintenance",
                e
            )
        } || hasError

        if (!hasError) {
            finishWithSuccess(wdb, work, "db-maintenance", "DB is OK")
            if (inputData.getBoolean(IS_MANUAL_LAUNCH, false)
                && !inputData.getBoolean(SUPPRESS_SUCCESS_NOTIFICATION, false)
            )
                processor.notifySuccess()
        }
        return Result.success(resultData)
    }

    companion object {
        private const val JOB_UNIQUE_NAME = "DatabaseMaintenance"
        private const val IS_MANUAL_LAUNCH = "IS_MANUAL_LAUNCH"
        private const val SUPPRESS_SUCCESS_NOTIFICATION = "SUPPRESS_SUCCESS_NOTIFICATION"

        fun runPeriodically(context: Context) {
            var policy = ExistingPeriodicWorkPolicy.KEEP
            try {
                val info = WorkManager.getInstance(context)
                    .getWorkInfosForUniqueWork(JOB_UNIQUE_NAME).get()
                if (info.isEmpty() || info.last().state.isFinished) {
                    policy = ExistingPeriodicWorkPolicy.KEEP
                } else if (info[0].state == WorkInfo.State.ENQUEUED) {
                    return
                }
            } catch (_: ExecutionException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            } catch (_: InterruptedException) {
                policy = ExistingPeriodicWorkPolicy.UPDATE
            }
            val now = currentLocalDateTime()
            var calendar = currentLocalDateTime().date.atTime(12, 0)
            if (now > calendar)
                calendar = calendar.date.plus(1, DateTimeUnit.DAY).atTime(12, 0)
            val scheduleRequest =
                PeriodicWorkRequest.Builder(
                    DatabaseMaintenanceWorker::class.java,
                    2,
                    TimeUnit.DAYS
                )
                    .setInitialDelay(
                        calendar.toInstant(TimeZone.currentSystemDefault())
                            .toEpochMilliseconds() - now.toInstant(TimeZone.currentSystemDefault())
                            .toEpochMilliseconds(),
                        TimeUnit.MILLISECONDS
                    )
                    .setBackoffCriteria(
                        BackoffPolicy.EXPONENTIAL,
                        PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                        TimeUnit.MILLISECONDS
                    )
                    .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                JOB_UNIQUE_NAME,
                policy,
                scheduleRequest
            )
        }

        fun runManually(context: Context, suppressNotification: Boolean = false) {
            val inputData = Data.Builder()
                .putBoolean(IS_MANUAL_LAUNCH, true)
                .putBoolean(SUPPRESS_SUCCESS_NOTIFICATION, suppressNotification)
                .build()
            val request = OneTimeWorkRequest.Builder(DatabaseMaintenanceWorker::class.java)
                .setInputData(inputData)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "$JOB_UNIQUE_NAME.ONCE",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request
            )
        }

        fun cancelPeriodically(context: Context) =
            WorkManager.getInstance(context).cancelUniqueWork(JOB_UNIQUE_NAME)
    }
}
