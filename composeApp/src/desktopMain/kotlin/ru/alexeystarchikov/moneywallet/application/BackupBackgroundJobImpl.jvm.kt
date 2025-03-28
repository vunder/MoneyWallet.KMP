package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.BackupBackgroundJob

actual class BackupBackgroundJobImpl : BackupBackgroundJob {
    override fun cancelAllSingle() {
        TODO("Not yet implemented")
    }

    override fun cancelPeriodically() {
        TODO("Not yet implemented")
    }

    override fun launchOnce(authHeader: String) {
        TODO("Not yet implemented")
    }

    override fun launchOnce(filename: String, authHeader: String) {
        TODO("Not yet implemented")
    }

    override fun launchPeriodically(daysPeriod: Int) {
        TODO("Not yet implemented")
    }
}