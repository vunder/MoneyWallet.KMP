package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.services.BackupWorker
import ru.alexeystarchikov.moneywallet.services.BackupWorker.Companion.ANY_JOB_UNIQUE_NAME
import ru.alexeystarchikov.moneywallet.services.BackupWorker.Companion.AUTH_HEADER
import ru.alexeystarchikov.moneywallet.services.BackupWorker.Companion.FILENAME
import ru.alexeystarchikov.moneywallet.services.BackupWorker.Companion.JOB_UNIQUE_NAME
import ru.alexeystarchikov.moneywallet.services.BackupWorker.Companion.PERIODIC_JOB_UNIQUE_NAME
import java.util.concurrent.TimeUnit

actual class BackupBackgroundJobImpl(
    private val context: Context
) : BackupBackgroundJob {
    override fun cancelAllSingle() {
        WorkManager.getInstance(context).cancelAllWorkByTag(JOB_UNIQUE_NAME)
    }

    override fun cancelPeriodically() {
        WorkManager.getInstance(context).cancelAllWorkByTag(PERIODIC_JOB_UNIQUE_NAME)
    }

    override fun launchOnce(authHeader: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val syncRequest = OneTimeWorkRequest.Builder(BackupWorker::class.java)
            .setConstraints(constraints)
            .addTag(JOB_UNIQUE_NAME)
            .setInputData(
                Data.Builder()
                    .putString(AUTH_HEADER, authHeader)
                    .build()
            )
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                JOB_UNIQUE_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                syncRequest
            )
    }

    override fun launchOnce(filename: String, authHeader: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val syncRequest = OneTimeWorkRequest.Builder(BackupWorker::class.java)
            .setConstraints(constraints)
            .addTag(JOB_UNIQUE_NAME)
            .addTag(ANY_JOB_UNIQUE_NAME)
            .setInputData(
                Data.Builder()
                    .putString(AUTH_HEADER, authHeader)
                    .putString(FILENAME, filename)
                    .build()
            )
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                JOB_UNIQUE_NAME + filename,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                syncRequest
            )
    }

    override fun launchPeriodically(daysPeriod: Int) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val backupWorkRequest: PeriodicWorkRequest =
            PeriodicWorkRequest.Builder(
                BackupWorker::class.java,
                daysPeriod.toLong(),
                TimeUnit.DAYS
            )
                .setConstraints(constraints)
                .setInitialDelay(
                    PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    PeriodicWorkRequest.MIN_PERIODIC_FLEX_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .addTag(PERIODIC_JOB_UNIQUE_NAME)
                .addTag(ANY_JOB_UNIQUE_NAME)
                .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                PERIODIC_JOB_UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                backupWorkRequest
            )
    }
}