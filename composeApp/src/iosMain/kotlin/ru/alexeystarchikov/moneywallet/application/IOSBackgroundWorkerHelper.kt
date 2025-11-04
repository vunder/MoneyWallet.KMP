package ru.alexeystarchikov.moneywallet.application

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.domain.BackgroundWorkerHelper
import ru.alexeystarchikov.moneywallet.services.DatabaseMaintenanceProcessor

class IOSBackgroundWorkerHelper(
    private val databaseMaintenanceProcessor: DatabaseMaintenanceProcessor
) : BackgroundWorkerHelper {
    override fun runDatabaseMaintenance(suppressNotification: Boolean) {
        CoroutineScope(Dispatchers.IO).launch {
            databaseMaintenanceProcessor.process(!suppressNotification)
        }
    }

    override fun runDatabaseMaintenancePeriodically() {
        scheduleDatabaseMaintenanceFunction()
    }

    override fun cancelDatabaseMaintenancePeriodically() {
        cancelDatabaseMaintenanceFunction()
    }
}

lateinit var scheduleDatabaseMaintenanceFunction: () -> Unit
lateinit var cancelDatabaseMaintenanceFunction: () -> Unit
