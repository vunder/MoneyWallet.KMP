package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent
import ru.alexeystarchikov.moneywallet.services.DatabaseBackupProcessor

class JVMBackupBackgroundJob(
    private val processor: DatabaseBackupProcessor
) : BackupBackgroundJob {
    override fun cancelAllSingle() {
    }

    override fun cancelPeriodically() {
    }

    override fun launchOnce(authHeader: String) = launch(authHeader, null)

    override fun launchOnce(filename: String, authHeader: String) = launch(authHeader, filename)

    override fun launchPeriodically(daysPeriod: Int) {
        GlobalBus.post(ShowSnackbarMessageEvent("Periodical backup is not available yet on desktop"))
    }

    private fun launch(authHeader: String, filename: String?) {
        CoroutineScope(Dispatchers.IO + Job()).launch {
            processor.process(authHeader, filename, false, {})
        }
    }
}
