package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.services.DatabaseBackupProcessor

class IOSBackupBackgroundJob(
    private val processor: DatabaseBackupProcessor
) : BackupBackgroundJob {
    override fun cancelAllSingle() {
//        TODO("IOSBackupBackgroundJob.cancelAllSingle: Not yet implemented")
    }

    override fun cancelPeriodically() {
        cancelDatabaseBackupFunction()
    }

    override fun launchOnce(authHeader: String) = launch(authHeader, null)

    override fun launchOnce(filename: String, authHeader: String) = launch(authHeader, filename)

    override fun launchPeriodically(daysPeriod: Int) {
        scheduleDatabaseBackupFunction(0)
    }

    private fun launch(authHeader: String, filename: String?) {
        CoroutineScope(Dispatchers.IO + Job()).launch {
            processor.process(authHeader, filename, false, {})
        }
    }
}

lateinit var scheduleDatabaseBackupFunction: (Int) -> Unit
lateinit var cancelDatabaseBackupFunction: () -> Unit
