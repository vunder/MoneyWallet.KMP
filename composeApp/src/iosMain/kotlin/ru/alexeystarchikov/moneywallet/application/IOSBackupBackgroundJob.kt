package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob

class IOSBackupBackgroundJob : BackupBackgroundJob {
    override fun cancelAllSingle() {
        TODO("IOSBackupBackgroundJob.cancelAllSingle: Not yet implemented")
    }

    override fun cancelPeriodically() {
        TODO("IOSBackupBackgroundJob.cancelPeriodically: Not yet implemented")
    }

    override fun launchOnce(authHeader: String) {
        TODO("IOSBackupBackgroundJob.launchOnce(String): Not yet implemented")
    }

    override fun launchOnce(filename: String, authHeader: String) {
        TODO("IOSBackupBackgroundJob.launchOnce(String, String): Not yet implemented")
    }

    override fun launchPeriodically(daysPeriod: Int) {
        TODO("IOSBackupBackgroundJob.launchPeriodically: Not yet implemented")
    }
}