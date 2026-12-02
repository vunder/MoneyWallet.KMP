package ru.alexeystarchikov.moneywallet.services

import android.content.Context
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ru.alexeystarchikov.moneywallet.BasicCoroutineWorker
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.worklog.IWorkDatabase
import ru.alexeystarchikov.moneywallet.models.worklog.LaunchType
import ru.alexeystarchikov.moneywallet.models.worklog.Work

class BackupWorker(
    context: Context,
    workerParams: WorkerParameters,
    wdb: IWorkDatabase,
    private val processor: DatabaseBackupProcessor,
    crashLogger: CrashLogger
) : BasicCoroutineWorker(context, workerParams, wdb, crashLogger) {
    override fun getLaunchType(): LaunchType {
        return if (tags.contains(JOB_UNIQUE_NAME))
            LaunchType.Manual
        else if (tags.contains(PERIODIC_JOB_UNIQUE_NAME))
            LaunchType.Periodical
        else
            LaunchType.Unknown
    }

    override suspend fun processWork(wdb: IWorkDatabase, work: Work): Result {
//        if (database.openHelper.readableDatabase.inTransaction())
//            return Result.retry()

        setProgress(resultData)
        val result = processor.process(
            inputData.getString(AUTH_HEADER),
            inputData.getString(FILENAME),
            tags.contains(PERIODIC_JOB_UNIQUE_NAME),
            { createCancelIndent() }
        )
        return when (result) {
            BackupOutcome.Success -> Result.success()
            BackupOutcome.Retry -> Result.retry()
            else -> Result.failure(resultData)
        }
    }

    private fun createCancelIndent() =
        WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)


    companion object {
        const val PERIODIC_JOB_UNIQUE_NAME = "periodic_autoBackup"
        const val JOB_UNIQUE_NAME = "autoBackup"
        const val ANY_JOB_UNIQUE_NAME = "any_backup_task"
        const val AUTH_HEADER = "AuthHeader"
        const val FILENAME = "Filename"
    }
}
