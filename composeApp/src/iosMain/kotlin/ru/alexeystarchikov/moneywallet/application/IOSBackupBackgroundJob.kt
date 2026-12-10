package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.services.DatabaseBackupProcessor

class IOSBackupBackgroundJob(
    private val processor: DatabaseBackupProcessor
) : BackupBackgroundJob {
    override fun cancelAllSingle() = cancelSingleDatabaseBackup()

    override fun cancelPeriodically() {
        cancelDatabaseBackupFunction()
    }

    override fun launchOnce(authHeader: String) = launch(authHeader, null)

    override fun launchOnce(filename: String, authHeader: String) = launch(authHeader, filename)

    override fun launchPeriodically(daysPeriod: Int) {
        scheduleDatabaseBackupFunction(0)
    }

    private fun launch(authHeader: String, filename: String?) {
        singleBackupJobs.launch(CoroutineScope(Dispatchers.IO)) {
            processor.process(authHeader, filename, false, {})
        }
    }
}

private val singleBackupJobs = SingleJobHolder()

// Called from the backup notification's Cancel action (AppDelegate) and from the settings screen
fun cancelSingleDatabaseBackup() = singleBackupJobs.cancel()

lateinit var scheduleDatabaseBackupFunction: (Int) -> Unit
lateinit var cancelDatabaseBackupFunction: () -> Unit
