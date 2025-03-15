package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceWorker

class BackgroundWorkerHelperImpl(private val context: Context) : BackgroundWorkerHelper {
    override fun runDatabaseMaintenance(suppressNotification: Boolean) {
        DatabaseMaintenanceWorker.runManually(context, suppressNotification)
    }
}